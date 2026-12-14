package com.muthukumar.weave.templates

/**
 * What the `templates` module is and how apps use it. Screen templates are whole screens — a collection, a
 * detail page, a form — built only from Weave components, with slots the app fills with its own data.
 *
 * Use a template when a screen is one Weave could standardise across apps; don't use one for a piece of a
 * screen — that is a component. Each template ships with a catalog recipe (`catalog/…/recipes`) and a page in
 * `docs/patterns/templates`.
 */
public object WeaveTemplatesInfo {
    /** The Weave version screen templates were introduced in (0.2.0). */
    public const val SINCE: String = "0.2.0"
}
