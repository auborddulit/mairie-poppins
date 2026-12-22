package io.github.auborddulit.mairiepoppins.maj

/**
 * Un numéro de version de l'appli, « X.Y.N » (guide du kit, § 13). Il se compare nombre par nombre, jamais comme un
 * texte : la 0.1.100 vient après la 0.1.99.
 */
data class NumeroDeVersion(val x: Int, val y: Int, val n: Int) : Comparable<NumeroDeVersion> {
    override fun compareTo(other: NumeroDeVersion): Int = compareValuesBy(this, other, { it.x }, { it.y }, { it.n })

    override fun toString(): String = "$x.$y.$n"

    companion object {
        private val FORME = Regex("""(\d{1,9})\.(\d{1,9})\.(\d{1,9})""")

        /** « 0.1.62 », et rien d'autre autour ; null sinon. */
        fun lire(texte: String): NumeroDeVersion? =
            FORME.matchEntire(texte)?.destructured?.let { (x, y, n) -> NumeroDeVersion(x.toInt(), y.toInt(), n.toInt()) }

        /**
         * L'étiquette d'une version publiée, « v0.1.62 ». Null pour l'étiquette mobile « latest » de la fabrication
         * commune, qui répète la dernière version sans dire son numéro.
         */
        fun deLEtiquette(etiquette: String): NumeroDeVersion? = if (etiquette.startsWith("v")) lire(etiquette.substring(1)) else null
    }
}
