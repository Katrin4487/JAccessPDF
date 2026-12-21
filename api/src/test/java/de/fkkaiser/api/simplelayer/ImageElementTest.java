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

import de.fkkaiser.model.structure.BlockImage;
import de.fkkaiser.model.structure.Element;
import de.fkkaiser.model.style.BlockImageStyleProperties;
import de.fkkaiser.model.style.ElementStyle;
import de.fkkaiser.model.style.StyleResolverContext;
import de.fkkaiser.model.style.StyleSheet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static de.fkkaiser.api.simplelayer.SimpleStyleManager.IMAGE_STYLE_NAME;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression test for {@link SimpleDocument.ImageElement#toModelObject}: its two
 * optional content fields (svgContent, base64Data) must land in the matching
 * {@link BlockImage} getters, not swapped. {@link SimpleDocumentBuilder} does not
 * currently expose a way to set either field, so this constructs the (package-private)
 * record directly - it still guards the mapping for whenever that builder support is added.
 *
 * <p>Also covers the style class an explicit content width resolves to.</p>
 */
@DisplayName("SimpleDocument.ImageElement Tests")
class ImageElementTest {

    @Test
    @DisplayName("Should map svgContent and base64Data to their matching BlockImage getters, not swapped")
    void shouldNotSwapSvgContentAndBase64Data() {
        SimpleDocument.ImageElement imageElement = new SimpleDocument.ImageElement(
                "images/logo.png", "Logo", null, "<svg>raw-svg-marker</svg>", "YmFzZTY0LW1hcmtlcg==");

        Element result = imageElement.toModelObject(new SimpleStyleManager());

        BlockImage blockImage = (BlockImage) result;
        assertEquals("<svg>raw-svg-marker</svg>", blockImage.getSvgContent());
        assertEquals("YmFzZTY0LW1hcmtlcg==", blockImage.getBase64Data());
    }

    @Test
    @DisplayName("Should use the default image style when no width is given")
    void shouldUseDefaultImageStyleWithoutWidth() {
        SimpleStyleManager styleManager = new SimpleStyleManager();

        BlockImage withoutWidth = (BlockImage) new SimpleDocument.ImageElement("images/logo.png")
                .toModelObject(styleManager);
        BlockImage blankWidth = (BlockImage) new SimpleDocument.ImageElement(
                "images/logo.png", "Logo", "  ", null, null).toModelObject(styleManager);

        assertEquals(IMAGE_STYLE_NAME, withoutWidth.getStyleClass());
        assertEquals(IMAGE_STYLE_NAME, blankWidth.getStyleClass());
        assertTrue(styleManager.buildStyleSheet().elementStyles().stream()
                        .filter(style -> IMAGE_STYLE_NAME.equals(style.name()))
                        .count() == 1,
                "No derived image style should be registered for a missing width");
    }

    @Test
    @DisplayName("Should reference a derived image style carrying the requested content width")
    void shouldReferenceDerivedStyleForWidth() {
        SimpleStyleManager styleManager = new SimpleStyleManager();

        BlockImage blockImage = (BlockImage) new SimpleDocument.ImageElement(
                "images/logo.png", "Logo", "10cm", null, null).toModelObject(styleManager);

        assertNotEquals(IMAGE_STYLE_NAME, blockImage.getStyleClass());

        BlockImageStyleProperties props = imageStyle(styleManager.buildStyleSheet(), blockImage.getStyleClass());
        assertEquals("10cm", props.getContentWidth());
        // inherited from the default image style
        assertEquals("center", props.getAlignment());
        assertEquals("uniform", props.getScaling());
    }

    @Test
    @DisplayName("Should reuse one derived style per width and keep different widths apart")
    void shouldDeduplicateDerivedStylesPerWidth() {
        SimpleStyleManager styleManager = new SimpleStyleManager();

        BlockImage first = (BlockImage) new SimpleDocument.ImageElement(
                "a.png", null, "100%", null, null).toModelObject(styleManager);
        BlockImage second = (BlockImage) new SimpleDocument.ImageElement(
                "b.png", null, "100%", null, null).toModelObject(styleManager);
        BlockImage third = (BlockImage) new SimpleDocument.ImageElement(
                "c.png", null, "8cm", null, null).toModelObject(styleManager);

        assertEquals(first.getStyleClass(), second.getStyleClass());
        assertNotEquals(first.getStyleClass(), third.getStyleClass());

        StyleSheet styleSheet = styleManager.buildStyleSheet();
        assertEquals("100%", imageStyle(styleSheet, first.getStyleClass()).getContentWidth());
        assertEquals("8cm", imageStyle(styleSheet, third.getStyleClass()).getContentWidth());
    }

    @Test
    @DisplayName("Should survive style resolution, which rebuilds the resolved style from the stylesheet")
    void shouldSurviveStyleResolution() {
        SimpleStyleManager styleManager = new SimpleStyleManager();

        BlockImage blockImage = (BlockImage) new SimpleDocument.ImageElement(
                "images/logo.png", "Logo", "12cm", null, null).toModelObject(styleManager);

        StyleSheet styleSheet = styleManager.buildStyleSheet();
        Map<String, ElementStyle> styleMap = new HashMap<>();
        styleSheet.elementStyles().forEach(style -> styleMap.put(style.name(), style));

        blockImage.resolveStyles(new StyleResolverContext(styleSheet, styleMap, null));

        assertNotNull(blockImage.getResolvedStyle());
        assertEquals("12cm", blockImage.getResolvedStyle().getContentWidth());
    }

    private static BlockImageStyleProperties imageStyle(StyleSheet styleSheet, String name) {
        return styleSheet.findElementStyleByName(name)
                .map(ElementStyle::properties)
                .filter(BlockImageStyleProperties.class::isInstance)
                .map(BlockImageStyleProperties.class::cast)
                .orElseThrow(() -> new AssertionError("No block image style named '" + name + "'"));
    }
}
