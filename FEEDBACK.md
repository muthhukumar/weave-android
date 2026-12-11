# User feedback on Weave: every issue and request, all sessions

Collected 2026-12-11 from every Weave session transcript (and the workspace session that started Weave).
Entries are close to verbatim and grouped by the message they came from, oldest first.
Status is **unverified** for all of them: the testing agents check each one against this list.
Later messages override earlier ones where they conflict (noted inline).

## A. Founding requests (workspace session, Weave's start)

1. One shared component library for native Android, with a separate design (theme) per app: Northstar, Atlas, Tide, Parcel, Canvas.
2. It is the foundation for future apps. Components and themes will grow; plan for additions.
3. Apps may be built by smaller models. Everything must be usable by them: trust the model, but have enough deterministic checks that any model, big or small, uses the components properly.
4. Use the latest stable versions; apps can be upgraded to support Weave.
5. Migration order: Northstar, Tide, Parcel; other apps as needed. (Later: "Drop the parcel for now.")

## B. Session 1085e6c3

6. "Everything that shows up in the app should come smoothly. Never instantly without any animation."
7. Ask questions with the question tool. Answers: push and watch CI; all changes in scope; reduce motion = short fade; lint strictness = catch both.
8. Weave must cover all the general components needed to build an app, not only those the current apps use. Check the other Android apps for the general components they need.
9. The user likes the design language in ~/Desktop/screenshots. Include its components, including scroll behaviour and micro-interactions the screenshots show.
10. Create a new design system (theme) from those screenshots, like Northstar. Where the screenshots lack something, substitute, but do not deviate from the original. This became the **Quill** theme.
11. Look only at the screenshots, not at the real product's design system.

## C. Session 2697444b / Phase 3

12. Implement all of Phase 3 together. The loop motions (ambientLoop, pulse, spin, shimmer) are named-in-spec.

## D. Phase 4 start

13. Replace the design-related skills with the single `weave` skill; agents just follow it.

## E. First UI review (catalog app)

14. The expanding animation is horrible.
15. Two ripple effects appear when a button is clicked.
16. The header title jumps. Don't translate-Y the title into the header.
17. The exit animation feels rigid.
18. Number roll: each digit should roll on its own, not all at the same time.
19. Pulse animation is too fast and the pattern is bad.
20. Spin needs a new animation.
21. In inputs, the focus colour and border colour are inconsistent, and both show at the same time.
22. "The scrolling animation is the worst of the worst." Scrolling is horrible.
23. The scaffold has UI issues.
24. The drawer animation doesn't do anything.
25. Nav bar: the ripple's border and size don't match the actual button. This happens in most places; double-check everywhere.
26. Top bar: UI and border inconsistency.
27. Menu item: the background colour differs from the menu's. If that comes from the catalog only, improve the presentation.
28. The menu opening animation looks cut off just before it reveals itself.
29. Dialog: the button border looks horrible.
30. Option sheet: the button border looks horrible.
31. Pressing a button also presses the text. Only the button shape should show the press.
32. Tooltip doesn't show anything.
33. Navigating back from a screen resets the scroll position. It must not. Make this a rule for consumers of the components too: a screen may opt in to resetting, but in a long list, opening an item and coming back must return to the same position.
34. The thinking-dots timing and pattern need work. It should be playful, not just jump around.
35. The skeleton is not visible in either theme.
36. "Just remove the damn scroll animation. It's not helping."
37. Fix scrolling only for the catalog app; plain smooth scrolling, no fancy lazy-loading effects.

## F. Second UI review (Northstar theme)

38. Remove all expand-related animation from screen transitions.
39. Pull-me doesn't work.
40. Reorderable list doesn't work.
41. The swipe animation doesn't feel right.
42. Canvas doesn't work.
43. The ripple in the disclosure row looks horrible.
44. Border issue in the card.
45. Every ripple must match its component's border (shape) and size.
46. Calendar month, light mode: a weird flash when a new date is selected.
47. The sparkline shows nothing.
48. The date-picker popup looks horrible: items aren't centre-aligned and the button has a border issue.
49. Check every component for these kinds of discrepancies.
50. Stepper: the number should move up or down, not land from the top instantly, crushing the previous number.
51. The ripple colour doesn't match or go along with its clickable element.
52. Radio list item: the pressed border isn't rounded. Same in other places, and in the checkbox.
53. The switch must not have a ripple.
54. Look closely at ripples everywhere; they are seen most, so they must be right.
55. The search-field click animation is too fast.
56. "The current exit animation looks very bad." Such animations shouldn't be in any part of the app; replace it with something nice.
57. Library: clicking a chip looks horrible; two chips look highlighted for a moment before the active one shows.
58. Scrolling needs improvement. Plain smooth scrolling is enough; no fancy animation.
59. The menu-entering animation needs rework.
60. Input borders need rework; check the new-task screen's input borders.
61. Settings screen: item spacing isn't consistent horizontally and vertically.
62. Settings popup: the three theme options had visible space between them in dark mode, but not in light mode. These colour and contrast issues exist in other places too. Light and dark mode must not look inconsistent.
63. Quill doesn't use its signature orange. Use it.
64. Quill doesn't look anything like the screenshots. Make it look like them; no complaints.
65. Remove any rule in code, memory, CLAUDE.md or AGENTS.md that prevented doing this.
66. Don't make design decisions alone; ask.
67. Address every issue mentioned before as well as these.
68. Decisions from the follow-up questions:
    - Quill matches the screenshots: orange for the brand mark, thinking text, focused input border and avatar; blue for toggles, checks and selection.
    - Screen transitions slide over. (Superseded by 70.)
    - Exits reverse the enter motion. (Superseded by 72.)
    - Press: the shape shrinks and the text stays full size.

## G. Current session (orchestration benchmark)

69. The page transition still looks bad.
70. The back animation looks very bad. Use an in-place transition, not a moving one.
71. Quill theme colours look weird and don't match each other.
72. The exit animation is bad. Replace it with `enter` or `gentle`.
73. The UI must be consistent: spacing, component look, everything. Inconsistency leaves a nagging feeling even when each part looks good.
74. Everything should work harmoniously. Find components, themes or anything else in the repo that lack harmony, fix them, and see whether it gives a better result.
75. Testing agents test the way a user would, try to break things, and proactively hunt for as many UI bugs as they can.

Working rules from this session (process, not UI issues; saving them is pending, see memory):
- Code changes are made by Sonnet agents (several, no Opus). The orchestrator assigns tasks and reviews code, and makes no code changes this session.
- Order: one agent verifies the fixes on the emulator, then one hunts for UI inconsistencies, then several fix the findings.
- Trust agents; no hard rules in prompts. Note each agent mistake, report it, and propose a deterministic check for it. Ask before adding each check.
- Ask before adding any memory or saved rule.
