Do not try to complete everything in one uncontrolled generation.

Start by inspecting the repository and creating the architecture and design system first.

Then implement Phase 1 completely and BUILD the Android project.

After Phase 1:

* run Gradle build
* fix every compilation error
* inspect the UI
* verify navigation
* verify theme consistency
* verify performance

Then proceed to Phase 2.

At the end of every phase, leave the repository in a working state.

Do not create placeholder screens unless the placeholder is explicitly marked as temporary and is part of the current implementation phase.

When you encounter an external credential requirement such as Supabase, Pinata, Alchemy, Reown, or Firebase configuration, create the correct integration code and configuration structure, document exactly what credential is required, and continue implementing everything else that does not require the secret.

Prioritize correctness over speed and polish over generic templates.
