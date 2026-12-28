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
