# Why Weave exists and how it should work: in the user's own words

Collected 2026-12-11 from every Weave session and the session that started it. The quotes are the user's
words, unedited (typos included). The short headings and linking notes are the only additions.
The list of concrete UI issues is in FEEDBACK.md.

## The name

> "Weave - this is from shadow slave weave concept"

## What it is

> "I want to create a design system and reusable components for native Android. I have five apps — Northstar,
> Atlas, Tide, Parcel, and Canvas — each with a different design. I want to build a single shared component
> library and create separate designs for each app on top of it, so each app can use its own design while
> sharing the same underlying components."

## Why it is being built: a foundation, for any model

> "Also the components will grow in the future. Why this is getting built is that in the future when I build a
> new app this will be used to build it. And the app might be built by a smaller model. So make sure the
> everything can be used by those model as well. Trust that model and have enough deterministic things that will
> ensure all the model big or small use these components properly. Plan for future addition to the theme and
> components as well. i want this to be a foundation."

> "Once this is build we'll update the each of the mentioned apps to use these. The order will be northstar,
> tide, parcel. Rest of the app will be built on need basis. Make sure we're using latest stable version of
> required things. We can upgrade the apps to support this."

Later: "Drop the parcel for now."

Choices made when setting it up:
- Shared through GitHub Packages.
- Themes live in the library repo.

## Complete, not just what today's apps use

> "does the design system account for all the components to build a app or only the components that are used
> in other apps? Check other android apps and see what kind of general components are needed and make sure to
> add them to the weave."

## The design language the user loves (Quill)

> "I really like the design system/language in this /Users/muthu/Desktop/screenshots. Checkout that and make sure
> to include components from there as well. Some screenshot will give insight on how the same component behave
> when you scroll and other micro stuff. Also create a new design system from that screenshot similar to
> northstar. The screenshot might not have all the things needs to complete the design system but be sure to
> follow the screenshot and for the one that lacks you can subsitute it. But do not deviate from the original."

> "Only look at the screenshot. That design system you don't have to know."

> "Also why the quill design is not using its signature orange kind of color. I need that color. And the design
> doesn't look anything like in the screenshot. I told you do make the design system as same as how its in the
> screenshot. So make it look like it. I don't want any complaint."

## Motion: Weave owns all animation

> "Everything that shows up in the app, should come smoothly. Never instantly without any animation."

The user chose these when asked:
- **Scope:** all changes animate, including selection colours, changing text and numbers, and changing sizes.
- **Reduce motion:** a short fade.
- **Strictness:** catch both UI emitted in loops and UI after an early return.

> "Add motion to Weave's scope and guardrails, the same way as colours:
> 1. Weave owns all animation. Define a named motion vocabulary in foundation (Weave.motion.*) … Each theme sets
>    the values; reduce motion is handled centrally.
> 2. Keep a registry, tokens/motion.json, listing every public motion with its purpose and an approved flag. …
>    New motions are added only in Weave, and only after I approve them from a catalog-app preview. Add a
>    "Motion" screen to the catalog that plays every motion in every theme.
> 3. Add published lint rules for apps (errors) … Each message names the Weave.motion replacement.
> 4. Custom drawn animation in an app (Tide's wave, Northstar's star) is allowed, but its timing must come from
>    Weave.motion specs.
> 5. Shared Weave components animate only through Weave.motion; Konsist enforces this inside the library too."

## How motion should feel (from the reviews)

- "The scrolling animation is the worst of the worst." / "Just remove the damn scroll animation. It not helping."
  / "Just even smooth scrolling is enough. No need for fancy animation."
- "Remove any expand related animation for screen transition. It looks horrible."
- "The current exit animation looks very bad. Such animations shouldn't be part of any part of the app. So make
  sure to remove this and replace with something nice." / "The exit animation is bad replace it with either enter
  or gentle."
- "It should looks like in place transition not moving transition"
- "On number roll each number should roll, not both at the same time." / "The stepper the number should move top
  and botton. Not land from top instantly like crushing the previous number."
- "The thinking dots animation timinig and pattern needs improvements. It should be playful not just jump around."
- "Pressing the button presses the text as well. Only make the button press feel animation."

## Ripples and borders: the most-seen detail

> "Everywhere there is a ripple then it should match its component border and size." "The riple color is not
> mathcing and not going along with the its clickable element." "Switch shouldn't have ripple effect. Make sure
> to have closer look on ripple effect. Give special attention to them and get these fixed. Because that is one
> of the major thing that is all the element and it will be most of the will be seen."

## Consistency and harmony: the core goal

> "The ui should be consistent. Spacing, component look, everything. Because the ui may look good but if its not
> consistent it will have this nagging feeling in the back."

> "Goal is consistent ui for better experience. Everything should work harmoniously. Try to achieve that in this
> repo. Some component or theme or anything that is in the repo might not have this harmoniousousness try to fix
> that and see whether that provides better result."

> "We cannot have ui looks like one in dark and light mode." (Contrast and colour must hold in both modes.)

## Behaviour apps rely on

> "And everytime I navigate back from a screen the scroll position getting reset. It shouldn't reset. Have these
> rules as well for the consumer of these components. If a screen scroll should be reset when navigation back for
> a paritcular screen then its fine. But if its a long list of items and clicking it and coming back from a screen
> should put me the same position."

## Quality bar

> "I don't know how you can say everything is done, when this much ui issues in a component library."
> "Pick up the slack bro. … Do not say sorry. Just code properly."
> "Make sure to check all the components and see for these discrepencies."
> "Make sure all the issues I have previous mentioned and these issues are addressed."
> "Do not make decisions on your own."

## How the work should be done: agents, testing, determinism

> "We'll replace the design related skill with only the new weave skill. The agents just has to follow it."

> "when dispatching tasks to agents trust that agent that it will perform well. Do not put hard rule and force it
> to follow things. If it makes mistake then you can note it down and tell me and we'll add a deterministic rule
> so that it can't even make that mistakes. Also do this proactively. For every mistake if it can be enforced in
> some way in deterministic way then do that. But before doing that get a confirmation every single time."

> "The goal of every testing agent is to break things. So that when we fix it, the app and ui will become robust.
> … Because I can only test so much and I might overlook. But a swarm of agent can find things I might miss and
> one agent might miss but the other agent can still find it."

> "It should be told to pro actively find more ui bugs like it gets a reward for finding more bugs and reporting
> like in rl training." "When testing test as how a user would use it. Also try to break it."

> "You can add more rules. I'm just giving a baseline. Save these somewhere as well, so the next session can pick
> it up in other project as well. Ask me before saving it."
