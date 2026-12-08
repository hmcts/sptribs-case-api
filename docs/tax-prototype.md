# Tax Chamber prototype (StTax)

A demo CCD case type for the First-tier Tribunal (Tax Chamber), built the same way as
`StNonRents`. It walks one appeal or application from receipt to closure through 18 events and
12 states, and it is a working definition, not a sketch: it generates, imports and runs
decentralised like the other case types in this service. See `docs/adding-a-case-type.md` for
the mechanism it relies on.

## What the Tax Chamber does

The Tax Chamber hears **appeals** against decisions of HMRC (mostly), Border Force or the
National Crime Agency. An appeal is made on form TaxAp1 and must be lodged within 30 days of the
decision. For direct-tax appeals HMRC must have reviewed the decision first. It also decides
**applications**, which have no decision being appealed: closure, postponement, hardship (indirect
tax, tied to an appeal) and Schedule 36 (an HMRC information-powers application, heard ex parte).

Every case is **direct or indirect** tax, and is put on a **track** that decides its route:
whether HMRC files a statement of case, whether a registrar gives directions, and whether the
case is decided on the papers or at a hearing.

## Where the source material is

The design comes from the converted GLiMR documentation in the cft-workspace, at
`apps/sptribs/docs/research/tax/` (start with its `README.md`, `INDEX.md` and `GLOSSARY.md`).
The trainer briefs under `training/` carry the process and the wording used for labels and help
text; the feature specs under `functional-spec/` carry the rules. GLiMR is the legacy system
being replaced; the documents are its functional specification and training pack.

## One case type, with kind and track as data

Appeals and applications, and the four tracks, are one case type (`StTax`), not several. The
reasoning is the one behind Non-Rents:

- The track decides the route, not the identity of the case. A case can change track, for
  example when HMRC's statement of case says it was miscategorised, and a case type cannot
  change under a case.
- GLiMR does the same. It has one case record whose tasks set a *stage* and a *disposal*; the
  track only selects which tasks the case is given. The disposals here (`WITHDRAWN`, `SETTLED`,
  `DECIDED`, `STRUCK_OUT`, `RETURNED_NOT_PURSUED`, `PTA_REFUSED`,
  `TRANSFERRED_TO_UPPER_TRIBUNAL`) follow that idea.
- The sections that belong to one branch (a decision appealed, hardship, a stay) are present on
  every case and shown by show conditions, so a re-route never loses data.

The discriminators are fields on the case: `appCaseKind`, `appApplicationType`, `appRespondent`,
`appTaxType`, `appAppealSubject`, `appAmountInDispute`, `catTrack` and `dirLevel`.

## States and routes

```mermaid
stateDiagram-v2
    [*] --> Received: create-case
    Received --> Accepted: pre-acceptance-check (accept)
    Received --> Returned: pre-acceptance-check (return)
    Returned --> Received: record-returned-information
    Returned --> Closed: record-returned-information (not pursued)

    Accepted --> AwaitingStatementOfCase: categorise-and-acknowledge
    Accepted --> ReadyToList: categorise-and-acknowledge (basic)

    AwaitingStatementOfCase --> AwaitingDecision: record-statement-of-case (default paper)
    AwaitingStatementOfCase --> WithRegistrar: record-statement-of-case (standard, complex)
    WithRegistrar --> ReadyToList: issue-directions

    AwaitingStatementOfCase --> ReadyToList: change-track
    WithRegistrar --> AwaitingDecision: change-track
    ReadyToList --> WithRegistrar: change-track
    ReadyToList --> AwaitingStatementOfCase: change-track

    AwaitingDecision --> ReadyToList: request-hearing (default paper)
    ReadyToList --> Listed: list-hearing
    Listed --> AwaitingDecision: record-hearing (heard)
    Listed --> ReadyToList: record-hearing (adjourned, postponed)
    AwaitingDecision --> Decided: issue-decision

    Decided --> PermissionToAppeal: apply-after-decision
    PermissionToAppeal --> ReadyToList: decide application (set aside granted)
    PermissionToAppeal --> Decided: decide application (set aside refused)
    PermissionToAppeal --> Closed: decide application (PTA granted or refused)
    Decided --> Closed: close-case

    Accepted --> Stayed: stay-case
    AwaitingStatementOfCase --> Stayed: stay-case
    WithRegistrar --> Stayed: stay-case
    ReadyToList --> Stayed: stay-case
    Listed --> Stayed: stay-case
    Stayed --> Accepted: lift-stay (to the stored state)

    Received --> Closed: withdraw-or-settle
    Accepted --> Closed: withdraw-or-settle
    Stayed --> Closed: withdraw-or-settle
```

`withdraw-or-settle` applies from every open state except `Decided` and `Closed`, and
`add-note` applies in every state without changing it; the diagram shows a few of those edges
only. `lift-stay` returns to whichever of the five stayable states the case was stayed from.

## Events

| Event id | Name | From | To | Role | GLiMR process step | Trainer brief |
|---|---|---|---|---|---|---|
| `create-case` | Create appeal or application | (none) | Received | Admin | Register an appeal or application; appeal vs application, tax type, respondent | Case Creation, Session 1 (Receiving an Appeal or Application) and Session 3 (Registering Appeals and Creating Case Files) |
| `pre-acceptance-check` | Pre-acceptance check | Received | Accepted, Returned | Admin | Pre-acceptance checklist: decision attached, representative appointed, in time, late reasons, hardship | Case Creation, Session 1 and "Additional Pre-Acceptance Checks" |
| `record-returned-information` | Record returned information | Returned | Received, Closed | Admin | Resubmission of a returned appeal, or the return not pursued | Case Creation, Session 4 (Returned Cases) |
| `categorise-and-acknowledge` | Categorise and acknowledge | Accepted | AwaitingStatementOfCase, ReadyToList | Admin | Categorise using the Appeal Categories, set the track, acknowledge, set the SOC due date | Case Creation, Session 2 (Categorisation and Referral); Case Progression, Session 1 |
| `record-statement-of-case` | Record statement of case | AwaitingStatementOfCase | AwaitingDecision, WithRegistrar | Admin | Receipt of HMRC's statement of case | Case Progression, Session 2 (Statements of Case and Directions) |
| `issue-directions` | Issue directions | WithRegistrar | ReadyToList | Registrar | Registrar's low-end or high-end directions | Case Progression, Session 2 |
| `change-track` | Change track | AwaitingStatementOfCase, WithRegistrar, ReadyToList | AwaitingStatementOfCase, ReadyToList, AwaitingDecision, WithRegistrar | Admin, Registrar | Re-categorise a case, for example when the SOC says it was miscategorised | Case Progression, Session 2 |
| `request-hearing` | Request hearing | AwaitingDecision | ReadyToList | Admin | A party asks for a hearing of a paper case | Case Progression, Session 1; Listing, Session 1 (Hearing Types) |
| `list-hearing` | List hearing | ReadyToList | Listed | Admin | Create the hearing booking; set the HMRC bundle date on the basic track | Listing and Hearings, Session 5 (Listing Hearings) |
| `record-hearing` | Record hearing | Listed | AwaitingDecision, ReadyToList | Admin | Complete, adjourn or postpone the hearing | Post-Hearing, Session 2 (Cancelling and completing bookings and hearings) |
| `issue-decision` | Issue decision | AwaitingDecision | Decided | Judge | Record and issue the decision | Post-Hearing, Session 3 (Issuing decisions); Session 1 (Case Status Updates) |
| `apply-after-decision` | Apply after decision | Decided | PermissionToAppeal | Admin | An application to set aside, or for permission to appeal (EX.1437, Ops.PA) | Post-Hearing, Session 5 (Permission to Appeal) |
| `decide-application-after-decision` | Decide set aside or PTA | PermissionToAppeal | ReadyToList, Decided, Closed | Judge | The judge's ruling on the application | Post-Hearing, Session 5 |
| `stay-case` | Stay case | Accepted, AwaitingStatementOfCase, WithRegistrar, ReadyToList, Listed | Stayed | Admin, Registrar | Clock stop (EX.1450, Ops.CL): lead case under Rule 18, ADR, other | Case Progression, Session 3 (Stayed cases) and Session 4 (Grouped Cases and Rule 18) |
| `lift-stay` | Lift stay | Stayed | the stored state | Admin, Registrar | End the clock stop | Case Progression, Session 3 |
| `withdraw-or-settle` | Withdraw or settle | any open state except Decided, Closed | Closed | Admin | Withdrawal or settlement disposal | Case Progression, Session 5 (Withdrawals and Settlements) |
| `close-case` | Close case | Decided | Closed | Admin | Disposal as decided | Post-Hearing, Session 1 |
| `add-note` | Add note | all | unchanged | Admin, Registrar, Judge | Case notes | Case Progression, Session 1 |

The roles are the existing ST_CIC ones, plus the super user on every event. Admin is
`ST_CIC_HEARING_CENTRE_ADMIN` and `ST_CIC_CASEWORKER`; the registrar is
`ST_CIC_SENIOR_CASEWORKER`; the judge is `ST_CIC_JUDGE`. Every other actor can read an event in
the case history but not run it.

## Track routing

| Track | Typical cases | Statement of case | After acknowledgement | After the SOC | Hearing |
|---|---|---|---|---|---|
| `DEFAULT_PAPER` | Late filing or late payment penalties up to 2,000 pounds | Due 42 days after acknowledgement | Awaits the SOC | Straight to AwaitingDecision | On the papers; `request-hearing` if a party asks |
| `BASIC` | Other penalties and surcharges, reasonable excuse | None | Straight to ReadyToList, directions given with the acknowledgement | n/a | HMRC bundle due 14 days before the hearing |
| `STANDARD` | Tax assessments, restoration | Due 60 days after acknowledgement | Awaits the SOC | To WithRegistrar for low-end or high-end directions, then ReadyToList | Listed |
| `COMPLEX` | As standard | Due 60 days after acknowledgement | Awaits the SOC | As standard | Listed |

`categorise-and-acknowledge` suggests the track when it opens, mirroring GLiMR's Appeal
Categories spreadsheet, and the user can override it:

| Appeal subject | Amount | Suggested track |
|---|---|---|
| Late filing penalty, late payment penalty | up to 2,000 pounds | `DEFAULT_PAPER` |
| Late filing penalty, late payment penalty | over 2,000 pounds | `BASIC` |
| VAT default surcharge, inaccuracy penalty | any | `BASIC` |
| Tax assessment, restoration | any | `STANDARD` |
| Other, or no subject (an application), or a penalty with no amount | | none; the clerk chooses |

`change-track` re-routes. To `BASIC` goes to ReadyToList. To any other track with no SOC yet
recorded goes back to AwaitingStatementOfCase with the due date recomputed for the new track.
With an SOC already recorded, `DEFAULT_PAPER` goes to AwaitingDecision and `STANDARD` or
`COMPLEX` to WithRegistrar. `record-statement-of-case` refuses an SOC that says the case was
miscategorised, and tells the user to use Change track first.

## Deliberately out

This prototype models the case's progression, not the systems around it:

- **The listing diary, judicial booking and panels.** `list-hearing` records a date, venue and
  type; the diary, panel selection and bookings belong to listing (and HMC).
- **Configuration administration.** Standard letters, case-detail fields and users are GLiMR
  Config Admin and User Admin, not case work.
- **Documents and Docmosis.** No letters, notices or bundles are generated or stored.
- **Work Allocation tasks.** GLiMR's task lists, brought-forward dates and daisy-chaining are
  not modelled as WA tasks; a due date is a field on the case.
- **Notifications.** Nothing is emailed or printed.
- **Fees.** Tax appeals carry none in this model.

## Contradictions in the source, and the choice made

- **Permission to appeal.** The Case Creation trainer brief says a PTA to the Upper Tribunal is
  registered as a new connected case. EX.1437 (Ops.PA) treats it as an application on the same
  case. This model follows EX.1437: `apply-after-decision` and
  `decide-application-after-decision` are events on the one case, so the decision, the
  application and its outcome sit in one history.
- **Returns.** The same brief says a returned appeal is registered with a "Returns" track and
  a resubmission becomes a connected case on the returned reference. Here a return is the
  `Returned` state, and resubmission moves the case back to `Received` to be checked again, so
  no second record or reference is needed.
- **Tracks.** The training and the Appeal Categories speak of five categories. This model has
  four tracks, and the registrar's low-end or high-end directions level is a separate field
  (`dirLevel`) rather than two more tracks, because the level is chosen after the SOC and does
  not change the route before it.

## Where the code is

Everything is under `uk.gov.hmcts.sptribs.tax`, mirroring `nonrents`:

- `ccd/` has the root config (`StTaxCaseTypeConfig`, with a grant for every state) and the
  `StTaxCaseView`.
- `model/` has `StTaxCaseData` (one `@JsonUnwrapped` complex per section), `StTaxState`, and the
  enums.
- `event/` has one component per event, plus the package-private `StTaxEvents` with the role
  groups and the `moveTo`, `unchanged`, `reject` and `close` helpers.
- `tab/` and `search/` have the ten tabs and the search and work-basket layouts.

The case type is registered as `CcdCaseType.TAX` and `CcdServiceCode.ST_TAX`, in the same
jurisdiction as Non-Rents, and listed in `values.preview.template.yaml`. The cftlib demo users
are the Non-Rents ones: `nonrents-admin@` is the case admin, `nonrents-lo@` the registrar and
`nonrents-judge@` the judge.

## Verified in XUI

Five Playwright tests drive XUI on a local `bootWithCCD -PlocalAuth`. Each step runs as the user who owns it. After every event, the test reads the case back from CCD to check the state the callback chose.

| Test | Route |
|---|---|
| Basic | a £2,500 late payment penalty, returned for a missing decision letter, resubmitted, accepted, Basic pre-filled, listed (bundle due 14 days before), heard, decided, closed |
| Standard | a late indirect-tax assessment with a representative. Accept is refused while the appeal is late without reasons. Then stayed behind a lead case and lifted back. The statement of case is refused while it says the case is miscategorised, and a change to the same track is refused. Moved to Complex, statement of case recorded, high-end directions from the registrar, adjourned, relisted, heard, dismissed, permission to appeal refused |
| Default Paper | a £100 late filing penalty, statement of case due in 42 days, decided on the papers ("Request hearing" offered), set aside, back to listing |
| Closure application | no decision page, Basic, a note added, settled |
| Case list | all the cases above appear under the StTax filter |

The run found one bug, now fixed. `stay-case` stored the post-state as the previous state. When CCD calls `aboutToSubmit`, `details` already holds the event's post-state; the state being left is on `beforeDetails`. The unit test missed this because it passed the old state on `details`. It now passes the states the way CCD does.
