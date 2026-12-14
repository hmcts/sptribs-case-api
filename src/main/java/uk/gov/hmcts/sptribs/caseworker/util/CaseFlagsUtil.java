package uk.gov.hmcts.sptribs.caseworker.util;

import lombok.Builder;
import uk.gov.hmcts.ccd.sdk.type.FlagDetail;
import uk.gov.hmcts.ccd.sdk.type.Flags;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.PartiesCIC;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class CaseFlagsUtil {
    public static final String ANONYMITY_FLAG_CODE = "CF0012";
    public static final String WELSH_FLAG_CODE = "CF0014";
    public static final String ACTIVE_STATUS = "Active";
    private static final String SUBJECT_ROLE = "subject";
    private static final String APPLICANT_ROLE = "applicant";
    private static final String REPRESENTATIVE_ROLE = "Representative";

    private CaseFlagsUtil() {
        //Hide utility class constructor
    }

    public static void initialiseFlags(CaseData data) {
        data.setCaseFlags(Flags
                              .builder()
                              .details(new ArrayList<>())
                              .partyName(null)
                              .roleOnCase(null)
                              .build());

        if (data
            .getCicCase()
            .getFullName() != null) {
            data.setSubjectFlags(createFlags(data
                                                 .getCicCase()
                                                 .getFullName(), SUBJECT_ROLE));
        }

        if (data
            .getCicCase()
            .getApplicantFullName() != null) {
            data.setApplicantFlags(createFlags(data
                                                   .getCicCase()
                                                   .getApplicantFullName(), APPLICANT_ROLE));
        }

        if (data
            .getCicCase()
            .getRepresentativeFullName() != null) {
            data.setRepresentativeFlags(createFlags(data
                                                        .getCicCase()
                                                        .getRepresentativeFullName(), REPRESENTATIVE_ROLE));
        }
    }

    public static void updateOrInitialiseFlags(CaseData data) {
        if (data.getCaseFlags() == null) {
            data.setCaseFlags(Flags
                                  .builder()
                                  .details(new ArrayList<>())
                                  .partyName(null)
                                  .roleOnCase(null)
                                  .build());
        }

        if (data.getSubjectFlags() == null) {
            data.setSubjectFlags(createFlags(data
                                                 .getCicCase()
                                                 .getFullName(), SUBJECT_ROLE));
        } else {
            data
                .getSubjectFlags()
                .setPartyName(data
                                  .getCicCase()
                                  .getFullName());
        }

        updateApplicantFlags(data);
        updateRepresentativeFlags(data);
    }

    public static void addFlag(CaseData data, FlagDetail flagDetail) {
        updateOrInitialiseFlags(data);

        Flags flags = data.getCaseFlags();
        if (flags
            .getDetails()
            .stream()
            .noneMatch(detailValue -> caseFlagDetailsEquals(detailValue.getValue(), flagDetail))) {
            flags
                .getDetails()
                .add(ListValue
                         .<FlagDetail>builder()
                         .id(UUID
                                 .randomUUID()
                                 .toString())
                         .value(flagDetail)
                         .build());
            data.setCaseFlags(flags);
        }
    }

    private static ListValue<FlagDetail> latestByCreatedDateOrLast(List<ListValue<FlagDetail>> flags) {
        if (flags.isEmpty()) {
            return null;
        }

        return flags
            .stream()
            .filter(flag -> flag.getValue() != null && flag
                .getValue()
                .getDateTimeCreated() != null)
            .max(Comparator.comparing(flag -> flag
                .getValue()
                .getDateTimeCreated()))
            .orElse(flags.getLast());
    }

    public static boolean isActiveFlag(ListValue<FlagDetail> flag) {
        return flag != null && flag.getValue() != null && ACTIVE_STATUS.equalsIgnoreCase(flag
                                                                                             .getValue()
                                                                                             .getStatus());
    }

    private static void updateRepresentativeFlags(CaseData data) {
        Set<PartiesCIC> parties = data.getCicCase().getPartiesCIC();
        boolean hasRepresentative = parties != null && parties.contains(PartiesCIC.REPRESENTATIVE);
        data.setRepresentativeFlags(updateOrCreatePartyFlags(data.getRepresentativeFlags(),
                                                             hasRepresentative, data
                                                                 .getCicCase()
                                                                 .getRepresentativeFullName(), REPRESENTATIVE_ROLE));
    }

    private static void updateApplicantFlags(CaseData data) {
        Set<PartiesCIC> parties = data.getCicCase().getPartiesCIC();
        boolean hasApplicant = parties != null && parties.contains(PartiesCIC.APPLICANT);
        data.setApplicantFlags(updateOrCreatePartyFlags(data.getApplicantFlags(),
                                                        hasApplicant, data
                                                            .getCicCase()
                                                            .getApplicantFullName(), APPLICANT_ROLE));
    }

    private static Flags updateOrCreatePartyFlags(Flags existingFlags, boolean hasParty, String partyName, String roleOnCase) {
        if (!hasParty) {
            return null;
        }

        if (existingFlags == null) {
            return createFlags(partyName, roleOnCase);
        }

        existingFlags.setPartyName(partyName);
        return existingFlags;
    }

    private static Flags createFlags(String partyName, String roleOnCase) {
        return Flags
            .builder()
            .details(new ArrayList<>())
            .partyName(partyName)
            .roleOnCase(roleOnCase)
            .build();
    }

    private static FlagDetail copyFlagDetail(FlagDetail sourceFlag) {
        if (sourceFlag == null) {
            return null;
        }

        FlagDetail copiedFlag = FlagDetail
            .builder()
            .name(sourceFlag.getName())
            .status(sourceFlag.getStatus())
            .nameCy(sourceFlag.getNameCy())
            .flagCode(sourceFlag.getFlagCode())
            .flagComment(sourceFlag.getFlagComment())
            .hearingRelevant(sourceFlag.getHearingRelevant())
            .availableExternally(sourceFlag.getAvailableExternally())
            .dateTimeCreated(sourceFlag.getDateTimeCreated())
            .dateTimeModified(sourceFlag.getDateTimeModified())
            .build();

        copiedFlag.setPath(sourceFlag.getPath());
        return copiedFlag;
    }

    /** Holds utility functions specific to the anonymity flag. */
    public static final DedupFlagManager ANONYMITY_FLAG_MANAGER = DedupFlagManager
        .builder()
        .name("RRO (Restricted Reporting Order / Anonymisation)")
        .nameCy("RRO (Gorchymyn Cyfyngiadau Adrodd / Anhysbys)")
        .flagComment("Applied anonymity")
        .flagCode(ANONYMITY_FLAG_CODE)
        .hearingRelevant(true)
        .build();

    /** Holds utility functions specific to the Welsh language flag. */
    public static final DedupFlagManager WELSH_FLAG_MANAGER = DedupFlagManager
        .builder()
        .name("Welsh forms and communications")
        .nameCy("Ffurflenni a chyfathrebiadau Cymraeg")
        .flagComment("Applied Welsh language")
        .flagCode(WELSH_FLAG_CODE)
        .hearingRelevant(true)
        .build();

    /**
     * Helper class for setting flags which can also be set by the Create Flag event. This deduplicates the flags when setting them.
     */
    @Builder
    public static class DedupFlagManager {
        private final String name;
        private final String nameCy;
        private final String flagComment;
        private final String flagCode;
        private final boolean hearingRelevant;
        @Builder.Default
        private final boolean availableExternally = false;

        private FlagDetail createNewFlag() {
            return FlagDetail
                .builder()
                .name(name)
                .nameCy(nameCy)
                .flagComment(flagComment)
                .flagCode(flagCode)
                .hearingRelevant(hearingRelevant ? YesOrNo.YES : YesOrNo.NO)
                .availableExternally(availableExternally ? YesOrNo.YES : YesOrNo.NO)
                .path(List.of(ListValue
                                  .<String>builder()
                                  .id(UUID
                                          .randomUUID()
                                          .toString())
                                  .value("Case")
                                  .build()))
                .status(CaseFlagsUtil.ACTIVE_STATUS)
                .dateTimeCreated(LocalDateTime.now())
                .build();
        }

        /**
         * Applies the flag to the case data. If a flag of that type already exists, you must provide that flag as the second argument,
         * and that existing flag must already be part of the case data; in that case, the existing flag is simply updated.
         */
        public void applyCaseFlag(CaseData data, ListValue<FlagDetail> existingFlag) {
            if (existingFlag != null && existingFlag.getValue() != null) {
                existingFlag
                    .getValue()
                    .setStatus(CaseFlagsUtil.ACTIVE_STATUS);
                existingFlag
                    .getValue()
                    .setFlagComment(flagComment);
                existingFlag
                    .getValue()
                    .setDateTimeModified(LocalDateTime.now());
                return;
            }

            CaseFlagsUtil.addFlag(data, createNewFlag());
        }

        /**
         * Merges all the flags of this type in the case data to a single flag, preserving the IDs used in the kept flag.
         * @return the merged flag, which is now part of the CaseData, if any flags of this type existed (otherwise returns null).
         */
        public ListValue<FlagDetail> mergeFlagsPreserveOriginalId(CaseData data, CaseData beforeData) {
            if (data == null || data.getCaseFlags() == null || data
                .getCaseFlags()
                .getDetails() == null) {
                return null;
            }

            List<ListValue<FlagDetail>> flagDetails = data
                .getCaseFlags()
                .getDetails()
                .stream()
                .filter(Objects::nonNull)
                .toList();

            if (flagDetails.isEmpty()) {
                return null;
            }

            List<ListValue<FlagDetail>> relevantFlags = flagDetails
                .stream()
                .filter(this::isRelevantFlagType)
                .toList();
            ;

            if (relevantFlags.isEmpty()) {
                return null;
            }

            Set<String> beforeFlagIds = getRelevantFlagIds(beforeData);
            ListValue<FlagDetail> originalFlag = this.selectTargetFlagToKeep(relevantFlags, beforeFlagIds);
            ListValue<FlagDetail> latestFlag = this.selectSourceFlag(relevantFlags, beforeFlagIds);

            if (originalFlag == null || latestFlag == null) {
                return null;
            }

            if (!originalFlag.equals(latestFlag)) {
                LocalDateTime originalCreatedAt = originalFlag.getValue() == null ? null : originalFlag
                    .getValue()
                    .getDateTimeCreated();
                originalFlag.setValue(copyFlagDetail(latestFlag.getValue()));
                if (originalFlag.getValue() != null) {
                    originalFlag
                        .getValue()
                        .setDateTimeCreated(originalCreatedAt);
                    originalFlag
                        .getValue()
                        .setDateTimeModified(LocalDateTime.now());
                }
            }

            List<ListValue<FlagDetail>> updatedFlagDetails = flagDetails
                .stream()
                .filter(flag -> !this.isRelevantFlagType(flag) || originalFlag.equals(flag))
                .toList();

            data
                .getCaseFlags()
                .setDetails(new ArrayList<>(updatedFlagDetails));
            return originalFlag;
        }

        private Set<String> getRelevantFlagIds(CaseData data) {
            if (data == null || data.getCaseFlags() == null || data
                .getCaseFlags()
                .getDetails() == null) {
                return new HashSet<>();
            }

            return data
                .getCaseFlags()
                .getDetails()
                .stream()
                .filter(Objects::nonNull)
                .filter(this::isRelevantFlagType)
                .map(ListValue::getId)
                .filter(id -> id != null && !id.isBlank())
                .collect(Collectors.toSet());
        }

        private ListValue<FlagDetail> selectTargetFlagToKeep(List<ListValue<FlagDetail>> relevantFlags,
                                                             Set<String> beforeRelevantFlagIds) {
            if (relevantFlags.isEmpty()) {
                return null;
            }

            return relevantFlags
                .stream()
                .filter(flag -> flag.getId() != null
                    && beforeRelevantFlagIds.contains(flag.getId()))
                .findFirst()
                .orElse(relevantFlags.getFirst());
        }

        private ListValue<FlagDetail> selectSourceFlag(List<ListValue<FlagDetail>> relevantFlags,
                                                       Set<String> beforeRelevantFlagIds) {
            if (relevantFlags.isEmpty()) {
                return null;
            }

            List<ListValue<FlagDetail>> newRelevantFlags = relevantFlags
                .stream()
                .filter(flag -> flag.getId() == null || !beforeRelevantFlagIds.contains(flag.getId()))
                .toList();

            if (!newRelevantFlags.isEmpty()) {
                return latestByCreatedDateOrLast(newRelevantFlags);
            }

            return latestByCreatedDateOrLast(relevantFlags);
        }

        private boolean isRelevantFlagType(ListValue<FlagDetail> flag) {
            return flag != null && flag.getValue() != null && flagCode.equals(flag
                                                                                  .getValue()
                                                                                  .getFlagCode());
        }
    }

    public static boolean caseFlagDetailsEquals(FlagDetail flagDetail1, FlagDetail flagDetail2) {
        return CASE_FLAG_DETAILS_COMPARATOR.compare(flagDetail1, flagDetail2) == 0;
    }

    private static final Comparator<FlagDetail> CASE_FLAG_DETAILS_COMPARATOR =
        Comparator
            .comparing(FlagDetail::getName, Comparator.nullsFirst(String::compareTo))
            .thenComparing(FlagDetail::getStatus, Comparator.nullsFirst(String::compareTo))
            .thenComparing(FlagDetail::getNameCy, Comparator.nullsFirst(String::compareTo))
            .thenComparing(FlagDetail::getFlagCode, Comparator.nullsFirst(String::compareTo))
            .thenComparing(FlagDetail::getFlagComment, Comparator.nullsFirst(String::compareTo))
            .thenComparing(FlagDetail::getHearingRelevant)
            .thenComparing(FlagDetail::getAvailableExternally);
}
