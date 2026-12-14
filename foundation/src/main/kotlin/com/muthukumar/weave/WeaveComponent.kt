package com.muthukumar.weave

/** Where a component sits in docs/components.md and the catalog app. */
public enum class WeaveCategory { Text, Actions, Inputs, Display, Layout, Feedback, Overlays, Navigation, Content, Media, Charts }

/**
 * What a screen template is for, in the shape of the screen rather than the domain: a collection, a detail page,
 * a form. The docs index groups templates by kind, so an agent looking for a screen finds one.
 */
public enum class WeaveTemplateKind { Shell, Collection, Detail, Form, Settings, Search, Entry, Status, Conversation, Feed, Dashboard, Calendar, Board, Session, Utility }

/**
 * Marks every public Weave component. The architecture tests require it on each public `@Composable` in
 * `components`, and the docs generator reads it.
 *
 * @param category section in the docs and catalog.
 * @param since the Weave version that added the component, e.g. "0.1.0".
 * @param keywords three to eight lowercase words an app developer would search for ("task", "amount", "unread").
 * The docs index is built from them, so an agent finds the component by what it is for, not by its name.
 */
@MustBeDocumented
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
public annotation class WeaveComponent(val category: WeaveCategory, val since: String, val keywords: Array<String> = [])

/**
 * Records what was redesigned in a component that already shipped, so a reader of docs/migration-0.2.md knows
 * why it looks or behaves differently. Repeatable: one line per version that changed it.
 *
 * @param version the Weave version that changed it, e.g. "0.2.0".
 * @param summary what changed, in one short sentence.
 */
@MustBeDocumented
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@Repeatable
public annotation class WeaveChanged(val version: String, val summary: String)

/**
 * Marks a public screen template: a whole screen an app fills with data through slots. Templates live in
 * `templates` and each comes with a catalog recipe; the docs generator groups them by [kind].
 *
 * @param kind the shape of the screen.
 * @param since the Weave version that added the template.
 * @param keywords three to eight lowercase words an app developer would search for ("inbox", "task list", "crud").
 */
@MustBeDocumented
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
public annotation class WeaveTemplate(val kind: WeaveTemplateKind, val since: String, val keywords: Array<String> = [])
