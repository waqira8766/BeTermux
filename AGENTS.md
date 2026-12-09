# BeTermux contribution rules

## Product

- Keep BeTermux free. Preserve GPL notices, upstream attribution, native Termux package compatibility, and existing user workflows.
- Keep the native PTY and terminal renderer as the execution surface. Build workspace controls around them.
- Leave AI agents, chat, provider SDKs, API key management, and AI CLI installation out of the app. Users can run their own tools in the terminal.

## Interface

- Design for the work the user came to do. Give terminal text, files, editor content, and previews the available space. Each persistent control must support a task, navigation, or meaningful status.
- Use an original BeTermux visual language. Reuse the app's theme roles and define shared typography, spacing, focus, and divider styles where needed. Use Warp as a reference for workflow only. Do not reproduce its branding, assets, or screen layouts.
- Keep work surfaces flat and use alignment, spacing, and dividers for structure. Reserve cards for genuinely separate objects. Avoid nested cards, rows of identical pills, decorative gradients or blur, oversized headings, redundant badges, and generic dashboard copy. Use accent color selectively for active state or an important action.
- Keep labels short and specific. Use recognizable icons, readable text, and accessible names for icon buttons. Avoid dead controls, demo content, fake progress, and empty areas filled with ornament.
- Adapt to available window space. Give compact windows one primary surface and let wide windows show useful adjacent panes. Preserve workspace, selection, scroll, and keyboard focus through resize, rotation, and restoration. Treat the on-screen keyboard and Android multi-window as layout constraints.
- Keep terminal text crisp and motion out of the output and input paths. Animate meaningful navigation or panel transitions, and honor reduced motion. Make state legible through text, shape, or semantics as well as color. Preserve Android touch target sizes, font scaling, TalkBack navigation, and hardware keyboard access.

## Implementation and review

- Land changes on the real runtime path. Every new control must perform its action, report failures, and preserve user data through cancellation or restoration. Insert attachment paths without submitting terminal commands.
- Prefer existing Android and Compose components and repository dependencies. Keep file operations off the UI thread, lazily create heavy previews, and bound caches and scrollback. Profile splits, media, and WebViews on representative 6 GB Android hardware when available.
- For each visible change, verify the full interaction on a compact phone and a wide tablet or resizable window. Cover applicable keyboard, focus, rotation, loading, empty, and failure states. Capture screenshots when an Android target is available and record checks that still require hardware.
- Run the relevant Gradle build and tests after each milestone. Record shipped behavior, evidence, and open work in `memory.md`. Count a feature as complete once it works through the app's normal entry point.
