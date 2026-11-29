# Clearify — Application description and user guide

## Document purpose and project status

This document describes the intended application, how people use it, and the proposed pages for each actor. Proposed frontend routes are separate from implemented backend endpoints. Detailed information and source rules belong in domain analysis.

The current local application has connected Clearify routes in `src/main/java/tuke/sk/clearify/frontend/src/app/clearify.routes.ts`, streaming chat, institution details, local review revisions and feedback. Database retrieval, live web sources and real sign-in remain unconnected. See documentation/overview.md for current boundaries.

## What Clearify is for

Clearify helps people understand what to do in a particular life situation and which institution to contact. A person describes the problem in their own words. The application recommends relevant institutions, presents practical next steps, and allows follow-up questions.

### Example user story

A person has completed a bachelor's degree and does not plan to continue studying. Clearify takes their circumstances, including whether they are already employed, into account and identifies relevant procedures involving the employment office and health insurer. The guidance is based on applicable sources and the person's situation; the example itself does not establish legal obligations or deadlines.

Institutions contribute sources and review information through their representatives. The platform aims to reduce manual entry: the model prepares drafts from supplied material and a responsible person reviews them.

## Actors

`Account` is the shared term for an account. The three account roles are USER, REPRESENTATIVE, and ADMIN. Guest describes access without signing in, rather than another account role.

| Actor | Purpose |
|---|---|
| USER | Asks questions, finds information, follows procedures, and contributes reviews and ratings. |
| REPRESENTATIVE | Represents an assigned institution and manages its sources, profile, information, and procedures. |
| ADMIN | Manages the platform, institutions, and accounts, and can also review and correct information. |
| Guest | Uses public search without signing in; cannot submit reviews or votes. |

## Basic user journey

1. The person describes their problem.
2. The chat asks for missing context when it is needed for relevant guidance.
3. The model uses available information and sources to prepare a response.
4. Results show relevant institutions and concise, practical guidance.
5. The person opens an institution or procedure detail.
6. The chat supports follow-up questions while retaining the original problem and the context of the selected branch.
7. A signed-in user can share an experience or report incorrect information.
8. The institution's representative reviews the feedback and confirms, corrects, or rejects the information.

## Proposed frontend pages

These paths describe the proposed navigation. They are connected as local frontend routes; backend identity and retrieval remain incomplete.

| Path | Content |
|---|---|
| `/login` | Sign in or continue as a guest. |
| `/user` | Entry point to the user area. |
| `/user/ask` | Describe the initial problem. |
| `/user/results?chat=:chatId` | Recommendations in the context of a particular conversation. |
| `/user/place/:institutionId` | Institution or branch details. |
| `/user/place/:institutionId?chat=:chatId&procedure=:procedureId` | Details with a selected procedure and conversation context. |
| `/user/info` | Institution directory. |
| `/user/info?category=:category` | Institution directory filtered by category. |
| `/user/faq` | Common problems and life situations. |
| `/user/profile` | Account profile, reputation, and activity. |
| `/representative` | Management of the assigned institution. |
| `/admin` | Platform administration. |

## Sign-in

The proposed `/login` page offers email and password, Google and Facebook sign-in, and an option to continue as a guest. The authentication integration still needs to be agreed and implemented.

After signing in, people can access features permitted by their account. Guests can search public information but cannot submit reviews or votes. The backend must enforce permissions; hiding frontend buttons is insufficient.

## Guide for USER

### Describe a problem

On `/user/ask`, the user describes their situation. Submitting it displays results and opens the chat automatically. If important details are missing, the chat asks for them.

### Results

Each card has a white background, a colored category tag, an institution name, and concise, practical guidance. The text should explain the next action for the person's situation. Applicable conditions and sources accompany the guidance.

Results support filtering by relevance, distance, and opening status. Location comes from the device or is entered manually.

### Institution details

The top section contains the name, category tag, and branch identification. Below the navigation and its dividing line, the proposed layout has two columns:

- Approximately 60% on the left: procedures and checklists, information and FAQ, and institution ratings.
- Approximately 40% on the right: address, contact details, opening hours, source links, and review date.

A procedure contains practical steps and an expandable “What to bring” section. The checklist lists documents and other useful items without completion statuses.

### Continue the conversation

The guide's proposed chat is a floating window in the bottom-right corner, opened through a message icon. It can be opened and closed without losing the conversation or draft message. Final placement belongs in the frontend design specifications.

Opening a branch or procedure adds that context to the original problem. The user can return to a saved conversation later. Institution representatives receive relevant feedback and proposed information for review rather than private conversations.

### Reviews and ratings

Institution ratings and procedure ratings are separate. A user shares an experience with a procedure, and others can vote it up or down. Reputation comes from votes; contribution and comment counts are separate activity measures.

Feedback also gives the institution's representative material to review and improve.

### Profile

The profile contains account information, reputation, and activity. Personal-data fields are `PLACEHOLDER` items in the current scope. Automatic form filling is deferred.

## Guide for REPRESENTATIVE

The proposed entry point is `/representative`. The following are functional sections or tabs; separate subsection URLs have not been agreed.

### Sources

The representative adds URLs and documents for the assigned institution. The model uses them to draft a branch profile, contact details, opening hours, FAQ, and common procedures.

### GrillMe — Review drafts

The platform presents short review questions and drafts. The representative confirms, corrects, or rejects them. The system records who approved information and when.

The content preparation flow is:

`Sources → Model draft → GrillMe → Approval or correction → Publication`

Rejected information does not appear as valid guidance. Planned repeat reviews consider new documents, FAQ, and information users could not find. The intended interval is configurable, monthly by default; a complete scheduler and notifications are not required for the current live demonstration.

### Create a procedure

The representative names a procedure. The model drafts it from available sources, followed by GrillMe review. The aim is to reduce the need to write the entire procedure manually.

### Feedback

The representative reviews experiences, reports, and suggested corrections within their assigned scope, then corrects, confirms, or removes information as appropriate.

## Guide for ADMIN

The proposed entry point is `/admin`. ADMIN manages the platform and can also review content.

ADMIN can:

- Add institutions and their branches.
- Create or assign a REPRESENTATIVE account.
- Approve an institution's representation.
- Manage accounts and institutions.
- Review and correct information and procedures.
- Handle moderation and reports within their permissions.

Subsection URLs have not been agreed.

## MVP scope

The MVP includes chat, institution recommendations, source processing including internet sources, generated profiles and procedures, GrillMe, reviews, and ratings. ADMIN can add an institution and its representative and can also review information. See [MVP scope and technical decisions](specifications/decisions.md).

## Planned live demonstrations

These demonstrations will be presented to the product owner. Their complete user flows must be implemented and work in the system for the presentation. They are required MVP outcomes, not static mockups or a narrated walkthrough of missing functionality. This requirement does not mean they are already implemented.

### After secondary school

Demonstrate guidance for a person finishing secondary school who needs information about registering with the employment office and related responsibilities.

The working flow includes describing the situation, answering relevant follow-up questions, receiving institution or branch recommendations and practical steps, viewing supporting information and dates, using a checklist, continuing the conversation in context, and submitting a review and rating.

### After a bachelor's degree

Demonstrate two distinct paths:

1. The person continues studying.
2. The person does not continue studying.

The application must take the answers and relevant circumstances into account and provide the appropriate guidance across institutions, including the employment office and health insurer where applicable, with connected steps and a checklist. The two paths must not produce the same generic procedure.

Specific obligations, deadlines, and eligibility claims must come from applicable sources and the relevant review process rather than being invented for the demonstration.

These scenarios exercise the application flow; they do not require separate buttons on the initial page.

## Currently implemented backend endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/status` | Returns the application name and status `UP`. |
| GET | `/actuator/health` | Technical backend health check. |
| POST | `/api/chat/stream` | Streaming AI response; provider credentials stay on the backend. |

See [StatusController.java](src/main/java/tuke/sk/clearify/backend/StatusController.java) and [application.properties](src/main/resources/application.properties) for implementation and configuration. Startup instructions are in [getting started](documentation/getting-started.md).

### APIs not yet implemented

Chat streaming is implemented. There are no persistence endpoints for accounts, saved conversations, search, institutions, sources, GrillMe, reviews or voting yet. Current management, feedback and history use local browser storage; remaining contracts must be agreed with the backend implementation.

The frontend paths in this guide are not backend endpoints and do not define API contracts.


## Current review and generation boundaries

Information items display Overené/Neoverené, the actual verification date and reviewer,
and the publication date of supporting sources when known. Upload dates are not substituted
for publication dates. Review applies to a specific content revision; edits invalidate old approval.
`generateProfile` currently prepares review drafts from attached source text. It does not invoke
AI or infer profile fields. The retrieval pipeline has ordered but disabled database, document
and web adapters. Actual retrieval and model-generated profiles remain later work.
