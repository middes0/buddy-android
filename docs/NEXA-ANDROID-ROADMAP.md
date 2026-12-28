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
