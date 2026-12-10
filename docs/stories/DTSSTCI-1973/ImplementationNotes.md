# DTSSTCI-1973 Implementation Notes

Notes on how the "Decision: Issue decision without a hearing" event was implemented, and where it departs from [Handoff.md](Handoff.md).

**Status:** code, unit tests and integration tests written. Nothing has been compiled or run yet: no build, no tests, no checkstyle. Functional tests are not written yet.

---

## Decisions that differ from the handoff

### 1) Notifications use the final-decision notification

The handoff suggested the "Decision issued" notification (`DecisionIssuedNotification`). That notification only reads the interim-decision fields (`caseIssueDecision`): which document to attach, and whether it was uploaded or made from a template. This event saves into the final-decision fields (`caseIssueFinalDecision`), so `DecisionIssuedNotification` would find no document.

The event uses `CaseFinalDecisionIssuedNotification` instead. That notification:
- reads the decision notice from `caseIssueFinalDecision`
- always attaches the final decision annex (`finalDecisionGuidance`), and throws a `NullPointerException` if the annex is missing

So the event renders the annex in its `submitted` callback before sending notifications, as `CaseworkerIssueFinalDecision` does.

#### How recipients differ from `CaseworkerIssueFinalDecision`

| | `CaseworkerIssueFinalDecision` | `CaseworkerIssueDecisionWithoutHearing` |
|---|---|---|
| Recipients page | None | Yes (`IssueDecisionWithoutHearingSelectRecipients`) |
| Who is notified | Worked out from the case data | The parties the user ticks (`notifyParty*` fields) |
| Subject | Always, unless the case subcategory is FATAL or MINOR | Only if selected |
| Respondent | Always | Only if selected |
| Representative | If `partiesCIC` contains REPRESENTATIVE | Only if selected |
| Applicant | If `partiesCIC` contains APPLICANT | Only if selected |
| At least one recipient required | n/a | Yes (`EventUtil.checkRecipient` in the page's mid-event) |
| Success banner | "Final decision notice issued", parties built from the rules above | "Decision notice issued", parties listed from `notifyParty*` via `MessageUtil.generateSimpleMessage(cicCase)` |

The new event therefore follows the recipient behaviour of `CaseworkerIssueDecision`, as the handoff asks ("Decision notices sent to parties selected in recipient step"). Only the notification class and its templates and attachments come from the final-decision flow.

### 2) Subject name on the generated document

The existing template-content classes (`DecisionTemplateContent`, `FinalDecisionTemplateContent`) fall back to the subject name from the latest completed hearing's summary. A case without a hearing has no completed hearing, so this would throw a `NullPointerException`.

`DecisionWithoutHearingTemplateContent` uses, in order:
1. the anonymised name, if anonymity is applied
2. the applicant's name, where `CicCaseFieldsUtil.useApplicantNameForSubject` says so (FATAL/MINOR subcategories)
3. the case's subject name (`cicCase.fullName`)

As specified, it also sets:
- `HearingDate`: the issue date (`LocalDate.now(clock)`, formatted `dd MMM yyyy`)
- `recordHearingVenueName` ("Held at"): `In chambers`
- `HearingTime`: empty

### 3) Existing final-decision pages are reused as they are

The notice, select-template, main-content, preview and upload pages are the existing `IssueFinalDecision*` classes. They bind to the same `caseIssueFinalDecision` fields with the same show conditions. So `PageShowConditionsUtil.issueDecisionWithoutHearingShowConditions()` only holds the one page specific to this event (the footer).

As a result these pages keep their "final decision" wording, e.g. "Create a final decision notice", "Edit Final Decision" and "Final decision notice preview". The notice page also says the decision annex is included automatically, which is true for this event (see section 1).

### 4) Panel members page not built

The handoff did not say what the page captures or where it appears in the document, and there is no Docmosis token for panel members. It was left out by agreement, with a `TODO DTSSTCI-1973` where it would go in `CaseworkerIssueDecisionWithoutHearing.configure`.

---

## What changed

### New event: `caseworker/event/CaseworkerIssueDecisionWithoutHearing.java`
- **ID / name:** `caseworker-issue-decision-without-hearing` / "Decision: Issue decision without a hearing"
- **States:** Submitted, CaseManagement, ReadyToList, AwaitingHearing
- **Grants:** same as `CaseworkerIssueDecision`; `publishToCamunda()`; `showSummary()`
- **Page order:**
  1. Notice option
  2. Select template (template route)
  3. Main content (template route)
  4. *(panel members: TODO)*
  5. Footer (template route)
  6. Preview (template route)
  7. Upload (upload route)
  8. Select recipients
  9. Outcome
- **`aboutToStart`:** resets `decisionSignature`
- **`aboutToSubmit`:**
  - saves the uploaded or generated document as `CaseDocumentType.FINAL_DECISION`
  - sets `finalDecisionDate` from the injected `Clock`
  - moves the case to `CaseClosed`
  - clears `decisionMainContent` and `decisionSignature`
  - leaves `notifyParty*` and the final-decision record unchanged
- **`submitted`:** renders the annex, notifies the selected parties, and shows either the success banner or a "notification failed" banner

### New pages (`caseworker/event/page/`)
- **`IssueDecisionWithoutHearingFooter`:** captures the signature and renders the document with `DecisionWithoutHearingTemplateContent` into `caseIssueFinalDecision.finalDecisionDraft`
- **`IssueDecisionWithoutHearingSelectRecipients`:** a copy of `IssueDecisionSelectRecipients`. The original hides its read-only name fields with a show condition on `caseIssueDecisionDecisionNotice`, a field that isn't in this event. The copy points the condition at `caseIssueFinalDecisionFinalDecisionNotice` instead.
- **`IssueDecisionWithoutHearingResult`:** the mandatory "Was the decision allowed or refused?" page

### Data
- New enum `ciccase/model/DecisionResultWithoutHearing` (ALLOWED / REFUSED)
- New retained field `CaseIssueFinalDecision.decisionOutcome` (CCD field `caseIssueFinalDecisionDecisionOutcome`, FixedRadioList)
- `CaseTypeTab`: the outcome is shown in the Final Decision section of Orders & Decisions when set
- `EventConstants.CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING`

### Template content
- New `document/content/DecisionWithoutHearingTemplateContent` (see section 2)

### Shared helper and refactor
- New `caseworker/util/DecisionNoticeDocumentHelper` with:
  - `resolveDocumentForPersistence(uploaded, generatedDraft)`: the uploaded document (with its category set to tribunal direction) if present, otherwise the draft, otherwise empty
  - `persistDecisionDocument(documentsService, document, caseId, type, errors)`: saves the document and adds a save failure to `errors` instead of throwing
- `CaseworkerIssueDecision` and `CaseworkerIssueFinalDecision` now use the helper instead of their private save methods. Their behaviour should be unchanged, and their existing tests should pass as they are.

### Unit tests (`src/test`)
- New:
  - `CaseworkerIssueDecisionWithoutHearingTest`
  - `DecisionNoticeDocumentHelperTest`
  - `DecisionWithoutHearingTemplateContentTest`
  - `IssueDecisionWithoutHearingFooterTest`
- `TestEventConstants`: new event ID added
- `TestConstants`: mid-event URLs for the footer and recipients pages (used by the IT)

### Integration tests (`src/integrationTest`)

New `caseworker/event/CaseworkerIssueDecisionWithoutHearingIT`, set up like `CaseworkerIssueFinalDecisionIT`: the real Spring context through MockMvc, with IDAM, `CaseDataDocumentService`, `NotificationServiceCIC` and `DocumentsRepository` mocked.

| Test | Checks |
|---|---|
| `shouldClearDecisionSignatureInAboutToStart` | The new event ID is routed and the signature is reset |
| `shouldRenderDocumentWithNoHearingContentInFooterMidEvent` | With no hearing list, the draft is set and the template data passed to the renderer has the hearing date = today, "Held at" = "In chambers", and an empty hearing time |
| `shouldValidateUploadedDocumentInUploadMidEvent` | The reused `issueFinalDecisionUpload` page works when called under this event |
| `shouldRequireAtLeastOneRecipientInSelectRecipientsMidEvent` | No recipients ticked gives the "select at least one" error |
| `shouldCloseCaseAndKeepFinalDecisionRecordInAboutToSubmitForTemplateRoute` | State is `CaseClosed`, `caseIssueFinalDecisionDecisionOutcome` = "Allowed", the date is today, and the notice option and draft are kept. Main content and signature are cleared and `notifyParty*` is kept. The document row is inserted as `TRIBUNAL_DIRECTION` |
| `shouldSetCategoryAndKeepOutcomeInAboutToSubmitForUploadRoute` | Outcome "Refused", and the uploaded document's category is `TD` |
| `shouldNotifyOnlySelectedPartiesOnSubmitted` | Representative and applicant are on the case but not ticked: only the subject and respondent are emailed, the annex is rendered, and the banner names only those two |
| `shouldReturnErrorBannerIfNotificationsFailOnSubmitted` | With no annex rendered, the notification fails and the failure banner is returned |

Notes:
- **No JSON fixture files.** The tests assert on individual fields rather than comparing whole responses. A cleared field counts as cleared whether the response omits it or sends null.
- **Banner assertions** hard-code `\n`, the same as the other tests.
- **Possible failure causes when first run:**
  - The footer test stubs `idamService.retrieveUser`, copied from the final-decision IT. If that stub turns out to be unnecessary, Mockito's strict stubbing may complain about it.
  - Date assertions use `LocalDate.now()`, so a run that crosses midnight can fail.

### Functional tests

Not written yet. Suggested coverage, modelled on `CaseworkerIssueFinalDecisionFT`:
1. **Footer mid-event:** renders a real PDF with the no-hearing content through Docmosis.
2. **About to submit (template and upload routes):** `CaseClosed`, today's date, the outcome kept, and one `DocumentEntity` with case document type FINAL_DECISION (6) and type `TRIBUNAL_DIRECTION` (requirements B and F).
3. **Submitted:** the banner lists only the selected parties, and `CorrespondenceEntity` rows exist only for them, with `eventType` starting `FINAL_DECISION_ISSUED_EMAIL` (requirements D and E).
4. **Submitted, unhappy path:** the final-decision FT's trigger (a null subcategory) doesn't apply here, because this event doesn't read the subcategory. One option is a selected subject with no email or address.
5. **Optional:** check the decision appears through the citizen dashboard documents endpoint.

---

## Not done
- Compile, unit tests, integration tests and checkstyle have not been run.
- Functional tests (see above).
- Work Allocation / DMN changes for the new event ID (out of scope, per the handoff). Tests that loop over every event ID, such as `CamundaTaskWaConfigurationTest`, `CamundaTaskCompletionTest` or a CCD definition check, may fail on the new ID for this reason.
- `docs/events-reference.md` does not list the new event yet.
- Panel members page (see section 4).
