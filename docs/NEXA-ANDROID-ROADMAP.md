# NEXA Android

This repository is the Android application project for NEXA, based on the upstream Buddy Android project.

## Product direction

NEXA is intended to ship as one native Android APK. The Buddy Android capabilities remain the device-integration layer; NEXA supplies the assistant identity, conversation experience, model connection, voice/personality and memory integration.

## Integration principles

- Keep the Android accessibility, screen-reading, interaction and app-launching capabilities intact.
- Rebrand the application as NEXA (name, launcher icon, onboarding and in-app wording).
- Replace the default assistant conversation backend with the NEXA service through an authenticated client.
- Keep user approval and Android permission boundaries for consequential device actions.
- Do not embed shared server credentials, including NEXA server-side secrets, in the APK. Android packages can be inspected. Use user authentication and short-lived, scoped credentials instead.
- Preserve upstream license notices and document changes from Buddy.

## Implementation sequence

1. Native app identity and NEXA visual system.
2. NEXA authentication and secure chat API client.
3. Conversation history and memory synchronization.
4. Voice interaction and interruption behavior.
5. Validate Android device tools, permission prompts and approval flow.
6. Build, sign and test the APK.

## Current status

The repository is a fork of Buddy Android. The `feature/nexa-rebrand` branch is the working branch. No NEXA APK has been built yet.

## Architecture inspection — 2026-12-27

The Android source has now been inspected before changing the agent pipeline:

- `ChatHub` owns Android chat sessions and run lifecycle.
- `Providers` and `Relay` route provider requests; provider credentials are stored through `Secrets`, encrypted with Android Keystore.
- `Tools` owns the phone/browser tool registry, dispatch and approval checks.
- `McpServer` exposes the local tools to supported agents.
- The accessibility and device-control implementation is separate from the remote model provider.

### Non-regression rule

Do not replace `ChatHub`, `Tools`, `McpServer`, the accessibility service, or approval handling to add NEXA. The integration must be an additional model/provider route, leaving Buddy's existing agents and tools available as fallback until NEXA has passed device tests.

### Security gate before the NEXA client

The existing NEXA `POST /api/chat` accepts a caller-supplied `userId` and does not currently authenticate that identity. The draft NEXA PR #39 adds an OpenAI-compatible adapter protected by one shared `NEXA_MOBILE_TOKEN`; that shared token must not be embedded in an APK. The adapter also buffers the NEXA response before emitting its compatibility stream, and explicitly advertises `tools: false`.

Therefore, do not merge or ship that adapter as the Android authentication solution. Before wiring NEXA into `Providers`/ `Relay`, implement a per-user/device pairing or sign-in flow that issues revocable, scoped credentials, and enforce the authenticated identity server-side rather than trusting `X-NEXA-USER-ID`. Keep provider secrets in Cloudflare, never in the APK. The Android client may store only a revocable user/device credential using the existing `Secrets` + Android Keystore mechanism.

### Current implementation checkpoint

- [x] Confirmed the Buddy chat/provider/tool architecture in source.
- [x] Confirmed device tools and approvals can remain untouched while adding a provider.
- [x] Identified and documented the unsafe shared-token shortcut.
- [ ] Implement NEXA per-user/device authentication on the backend.
- [ ] Add NEXA as an optional provider route through the existing provider/Relay abstractions.
- [ ] Add tool-call translation only after the backend can safely request a limited, explicit set of Buddy tools.
- [ ] Validate fallback to existing Buddy agents and all phone-tool approval paths.
- [ ] Build and test the APK on an Android device.

## Native NEXA pairing client — 2026-12-27

Implemented in the Android branch:

- Added a NEXA provider preset pointing to the current Pages API base.
- Added `NexaPairing`, which exchanges the pairing code at `/api/v1/session` for a signed 30-day Bearer session.
- The pairing code is not saved. The returned session is stored through the existing `Secrets` class, which encrypts values with Android Keystore.
- The normal Buddy provider relay sends the session as Authorization; the JWT is never written into Buddy's Linux provider files.
- Existing providers remain available as before.

Important limitation:

- The current NEXA OpenAI-compatible adapter is text-only. It does not bridge Buddy's phone tools yet. The backend now explicitly rejects requests containing tool definitions or tool-call messages with HTTP 501 instead of silently dropping them. Until the permission-gated Android tool bridge exists, keep using an existing Buddy provider for tasks that need screen reading, taps, typing, or device actions.
- The backend pairing endpoint must be deployed from the NEXA integration branch before pairing can work.
- No APK build or physical-device test has passed yet.

## NEXA MCP tool forwarding — 2026-12-27

Backend support has now been added in the NEXA integration branch:

- Buddy's OpenAI Chat Completions requests can include the native MCP phone tool schemas named `mcp__phone__*`.
- NEXA forwards those schemas to its server-side Groq agent while retaining the NEXA system prompt and contextual user memories.
- NEXA's own `calculate` and `search_web` tools continue to execute server-side.
- When the model requests a phone action, the backend returns an OpenAI-compatible `tool_calls` response. The Buddy agent runtime then invokes its existing local MCP server.
- Tool results are sent back to NEXA as normal assistant/tool messages so the model can continue and report what actually happened.

Safety boundary:

- The NEXA server does not execute Android actions and has no direct access to the phone.
- Buddy's local MCP handler remains responsible for tool dispatch, screen/accessibility checks, approval cards, permission checks, refusal handling and run rules.
- Only tool schemas whose names match the Buddy phone namespace are forwarded. The backend rejects unknown tool schemas and does not accept arbitrary remote actions.

Not yet verified:

- The backend syntax validation passed for the bridge implementation, but the Cloudflare Pages deployment checks were still failing at the time of the latest check.
- No Buddy APK has been built or tested on a physical device. The bridge must be tested with harmless actions first (for example, listing apps or reading a non-sensitive screen) before enabling broader use.
- Do not merge either pull request or describe the Android integration as complete until deployment and end-to-end device tests pass.
