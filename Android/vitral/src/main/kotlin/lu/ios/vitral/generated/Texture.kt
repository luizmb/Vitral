// Generated from Tokens/*.json by Scripts/GenerateTokens.swift. Edit the JSON, not this file.
package lu.ios.vitral

import androidx.annotation.DrawableRes

/**
 * The seamless textures Vitral ships (Poly Haven, CC0; see CREDITS.md): small tiles that
 * repeat to fill any space.
 */
public enum class Texture(
    public val family: Family,
    @param:DrawableRes internal val light: Int,
    @param:DrawableRes internal val dark: Int = light,
) {
    /** Cherry in light mode, sapele (African mahogany) in dark mode. */
    Wood(Family.Woods, R.drawable.vitral_texture_wood, R.drawable.vitral_texture_wood_dark),
    /** Ash in light mode, black walnut in dark mode. */
    WoodPale(Family.Woods, R.drawable.vitral_texture_wood_pale, R.drawable.vitral_texture_wood_pale_dark),
    Oak(Family.Woods, R.drawable.vitral_texture_oak),
    Walnut(Family.Woods, R.drawable.vitral_texture_walnut),
    Teak(Family.Woods, R.drawable.vitral_texture_teak),
    Rosewood(Family.Woods, R.drawable.vitral_texture_rosewood),
    LacqueredCherry(Family.Woods, R.drawable.vitral_texture_lacquered_cherry),
    Hinoki(Family.Woods, R.drawable.vitral_texture_hinoki),
    Planks(Family.Woods, R.drawable.vitral_texture_planks),
    Marble(Family.Stones, R.drawable.vitral_texture_marble),
    MarbleTiles(Family.Stones, R.drawable.vitral_texture_marble_tiles),
    MarbleMosaic(Family.Stones, R.drawable.vitral_texture_marble_mosaic),
    Terrazzo(Family.Stones, R.drawable.vitral_texture_terrazzo),
    Slate(Family.Stones, R.drawable.vitral_texture_slate),
    SlatePatterned(Family.Stones, R.drawable.vitral_texture_slate_patterned),
    Sandstone(Family.Stones, R.drawable.vitral_texture_sandstone),
    Granite(Family.Stones, R.drawable.vitral_texture_granite),
    Concrete(Family.Stones, R.drawable.vitral_texture_concrete),
    Linen(Family.Fabrics, R.drawable.vitral_texture_linen),
    Cotton(Family.Fabrics, R.drawable.vitral_texture_cotton),
    Denim(Family.Fabrics, R.drawable.vitral_texture_denim),
    Velvet(Family.Fabrics, R.drawable.vitral_texture_velvet),
    Corduroy(Family.Fabrics, R.drawable.vitral_texture_corduroy),
    Herringbone(Family.Fabrics, R.drawable.vitral_texture_herringbone),
    Leather(Family.Fabrics, R.drawable.vitral_texture_leather),
    LeatherWhite(Family.Fabrics, R.drawable.vitral_texture_leather_white),
    LeatherRed(Family.Fabrics, R.drawable.vitral_texture_leather_red),
    MetalPlate(Family.Metals, R.drawable.vitral_texture_metal_plate),
    ;

    /** Whether the tile has its own dark version, and so isn't dimmed in the dark. */
    public val followsAppearance: Boolean get() = light != dark

    /** What a texture is made of. */
    public enum class Family { Woods, Stones, Fabrics, Metals }
}
