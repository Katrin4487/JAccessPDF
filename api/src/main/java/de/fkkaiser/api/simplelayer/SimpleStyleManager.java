/*
 * Copyright 2025 Katrin Kaiser
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.fkkaiser.api.simplelayer;

import de.fkkaiser.model.annotation.Internal;
import de.fkkaiser.model.structure.ElementTargetType;
import de.fkkaiser.model.style.*;
import de.fkkaiser.model.style.builder.StandardElementStyles;
import de.fkkaiser.model.style.builder.StandardTextStyles;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


/**
 * Manages default styles for SimpleDocument.
 * <p>
 * This class provides a centralized style management system that creates
 * PDF/UA compliant styles using Open Sans as the default font family.
 * It handles text styles, element styles, and page master configurations.
 * </p>
 *
 * <p>Instances are stateful: while the document model is being built, elements may
 * request additional derived styles (see {@link #styleNameForImageWidth(String)}).
 * {@link #buildStyleSheet()} must therefore be called <em>after</em> the document
 * model has been built, so that those styles are part of the resulting stylesheet.</p>
 *
 * @author Katrin Kaiser
 * @version 1.2.0
 */
@Internal("Used internally by SimpleDocumentBuilder")
class SimpleStyleManager {

    // Element Style Identifier (names)
    // These delegate to StandardElementStyles instead of keeping separate literals,
    // so the names used here can never drift out of sync with what is actually
    // registered in the StyleSheet built by buildStyleSheet() below.
    /** style name for the default A4 page master style **/
    static final String PAGE_MASTER_STYLE_NAME = StandardElementStyles.PAGE_MASTER_STYLE_NAME;
    /** style name for the paragraph style **/
    static final String PARAGRAPH_STYLE_NAME = StandardElementStyles.PARAGRAPH_STYLE_NAME;
    /** style name for unordered list style **/
    static final String UNORDERED_LIST_STYLE_NAME = StandardElementStyles.UNORDERED_LIST_STYLE_NAME;
    /** style name for ordered list style **/
    static final String ORDERED_LIST_STYLE_NAME = StandardElementStyles.ORDERED_LIST_STYLE_NAME;
    /** style name for image style **/
    static final String IMAGE_STYLE_NAME = StandardElementStyles.IMAGE_STYLE_NAME;
    /** style name for table style **/
    static final String TABLE_STYLE_NAME = StandardElementStyles.TABLE_STYLE_NAME;
    /** style name for table header cell style **/
    static final String TABLE_HEADER_CELL_STYLE_NAME = StandardElementStyles.TABLE_HEADER_CELL_STYLE_NAME;
    /** style name for normal table cell style **/
    static final String TABLE_CELL_STYLE_NAME = StandardElementStyles.TABLE_CELL_STYLE_NAME;

    // Text style identifier (names)

    /**
     * Default font family used for all text styles.
     * PDF/UA requires embedded fonts for accessibility compliance.
     */
    static final String FONT_FAMILY = "Open Sans";

    /** Name prefix for the image styles derived from an explicit content width. */
    private static final String IMAGE_WIDTH_STYLE_PREFIX = IMAGE_STYLE_NAME + "--w-";

    /**
     * Content width to generated style name, in registration order. Acts as the
     * deduplication cache for {@link #styleNameForImageWidth(String)}.
     */
    private final Map<String, String> imageWidthStyleNames = new LinkedHashMap<>();


    /**
     * Builds a complete StyleSheet with PDF/UA compliant default styles.
     * <p>
     * The stylesheet includes:
     * <ul>
     *   <li>Text styles for default text and headings (levels 1-6)</li>
     *   <li>Element styles for paragraphs, headings, lists, images, and tables</li>
     *   <li>Page master style for A4 portrait layout</li>
     * </ul>
     * All styles use the configured font family (Open Sans by default) which must
     * be embedded for PDF/UA accessibility compliance.
     * </p>
     *
     * @return a fully configured StyleSheet with all default styles
     */
    StyleSheet buildStyleSheet() {
        StyleSheet base = StandardElementStyles.styleSheetForFontFamily(FONT_FAMILY);

        if (imageWidthStyleNames.isEmpty()) {
            return base;
        }

        BlockImageStyleProperties imageDefaults = base.findElementStyleByName(IMAGE_STYLE_NAME)
                .map(ElementStyle::properties)
                .filter(BlockImageStyleProperties.class::isInstance)
                .map(BlockImageStyleProperties.class::cast)
                .orElseGet(BlockImageStyleProperties::new);

        List<ElementStyle> elementStyles = base.elementStyles() == null
                ? new ArrayList<>()
                : new ArrayList<>(base.elementStyles());

        for (Map.Entry<String, String> entry : imageWidthStyleNames.entrySet()) {
            BlockImageStyleProperties props = imageDefaults.copy();
            props.setContentWidth(entry.getKey());
            elementStyles.add(new ElementStyle(
                    entry.getValue(),
                    ElementTargetType.BLOCK_IMAGE,
                    props
            ));
        }

        return new StyleSheet(base.textStyles(), elementStyles, base.pageMasterStyles(), base.defaults());
    }

    /**
     * Returns the name of the image element style that renders an image with the
     * given content width, registering that style on first use.
     *
     * <p>The width is not written onto the element itself: style resolution happens
     * later in the generation pipeline and rebuilds every resolved style from the
     * stylesheet, so anything set on an element beforehand would be discarded.
     * Instead a derived style is registered here and referenced by the element's
     * style class. Styles are deduplicated per width, so a document using the same
     * width ten times registers one style.</p>
     *
     * @param width the content width (e.g. {@code "10cm"}, {@code "100%"}, {@code "auto"});
     *              may be {@code null} or blank for the default image style
     * @return the style name to use as the element's style class; never {@code null}
     */
    String styleNameForImageWidth(String width) {
        if (width == null || width.isBlank()) {
            return IMAGE_STYLE_NAME;
        }
        return imageWidthStyleNames.computeIfAbsent(width.trim(), this::newImageWidthStyleName);
    }

    /**
     * Builds a unique, readable style name for a content width, e.g.
     * {@code "image-default--w-100pct"} for {@code "100%"}.
     *
     * @param width the already trimmed, non-blank content width
     * @return a style name that is unique among the registered image width styles
     */
    private String newImageWidthStyleName(String width) {
        String slug = width.toLowerCase(Locale.ROOT)
                .replace("%", "pct")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");

        if (slug.isEmpty()) {
            slug = String.valueOf(imageWidthStyleNames.size() + 1);
        }

        String candidate = IMAGE_WIDTH_STYLE_PREFIX + slug;
        String unique = candidate;
        int suffix = 2;
        while (imageWidthStyleNames.containsValue(unique)) {
            unique = candidate + "-" + suffix++;
        }
        return unique;
    }
}
