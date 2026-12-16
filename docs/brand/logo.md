# Brand mark

Sarathi means charioteer. The mark is a chariot wheel with one spoke leaving the rim as a control
arrow: the wheel is the assistant, the arrow is the command, and the user is the one holding the
reins. The idea is that Sarathi steers a task and never decides on its own.

## Files

| File | Purpose |
| --- | --- |
| `core-designsystem/src/main/res/drawable/ic_sarathi_mark.xml` | Single source of truth for the geometry, also used in the app as `SarathiMark`. |
| `app/src/main/res/drawable/ic_launcher_background.xml` | Indigo gradient behind the mark. |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` | Adaptive icon: background, foreground and themed-icon layer. |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml` | Round variant of the same adaptive icon. |

The same vector powers the launcher icon, the themed (monochrome) icon and the in-app brand mark, so
there is only one geometry to maintain. Everything is vector, so no density-specific assets exist.

## Geometry

- Canvas: 108 x 108 with a 72 dp safe zone; the mark stays inside it, so no launcher mask clips it.
- Wheel: centre `(54, 54)`, rim radius `20`, rim stroke `4`, seven spokes at `45` degree steps.
- Hub: filled circle of radius `6`.
- Arrow: one spoke continuing past the rim at `45` degrees with a triangular head.

## Colour

| Role | Hex | Use |
| --- | --- | --- |
| Primary | `#3D5AFE` | Wheel, background gradient start, app primary colour. |
| Primary deep | `#1F3EC8` | Background gradient end. |
| Accent | `#FFB300` | The command arrow. |
| Surface | `#FFFFFF` | Wheel on the indigo field. |

The values match `core-designsystem/src/main/java/com/quraeshi/sarathi/core/designsystem/theme/Color.kt`,
so the icon and the in-app theme cannot drift apart.

## Rules

- Keep clear space of at least half the rim radius around the mark.
- Do not rotate, skew, add shadows, or place the mark on a low-contrast background.
- Do not recolour the arrow to the primary colour; the amber accent carries the "command" meaning.
- The themed-icon layer is expected to be a flat silhouette; the system tints it, so gradients and
  multiple colours are not used there.
