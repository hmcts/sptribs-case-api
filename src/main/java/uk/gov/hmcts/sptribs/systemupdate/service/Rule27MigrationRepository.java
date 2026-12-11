package uk.gov.hmcts.sptribs.systemupdate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
@Repository
@Slf4j
public class Rule27MigrationRepository {

    public static final String REFERENCE = "reference";
    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    private static final String SELECT_LIST_OF_CASE_IDS_WITH_RULE_27_ORDERS =
        "SELECT reference FROM ccd.case_data cd WHERE "
        + "cd.data @?? '$.**.orderContentOrderTemplate ? (@ == \"CIC3_Rule_27\")'";

    private static final String UPDATE_RULE_27_ORDERS_TO_GENERAL_DIRECTIONS_ORDERS =
            "UPDATE ccd.case_data cd SET data = "
                + "replace(cd.data::text, '\"orderContentOrderTemplate\": \"CIC3_Rule_27\"', "
                + "'\"orderContentOrderTemplate\": \"CIC6_General_Directions\"')::jsonb "
                + "WHERE cd.reference = :reference";

    public List<Long> getAppealNumbersWithRule27OrderTemplates() {
        List<Long> results;

        try {
            results = namedParameterJdbcTemplate.query(SELECT_LIST_OF_CASE_IDS_WITH_RULE_27_ORDERS,
                (rs, rowNum) -> rs.getLong(REFERENCE)
            );

        } catch (DataAccessException dataAccessException) {
            log.error("Failed to retrieve cases with Rule 27 order templates");
            throw new Rule27MigrationRepositoryException(
                "Error whilst retrieving cases with Rule 27 order templates from case data", dataAccessException);
        }

        if (results.isEmpty()) {
            log.info("No cases using CIC3_Rule_27 template found");
            return results;
        }

        return results;
    }

    public boolean updateRule27OrderTemplateToGeneralDirectionsOrderTemplate(long reference) {
        return namedParameterJdbcTemplate.update(UPDATE_RULE_27_ORDERS_TO_GENERAL_DIRECTIONS_ORDERS,
                Map.of(REFERENCE, reference)) == 1;
    }
}
