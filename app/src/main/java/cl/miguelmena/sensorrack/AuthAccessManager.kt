package cl.miguelmena.sensorrack

object AuthAccessManager {
    private val correosAutorizados = setOf(
        "miguelsebastian.gm@gmail.com",
    )

    fun esCorreoAutorizado(email: String?): Boolean {
        val normalizado = email?.trim()?.lowercase() ?: return false
        return normalizado in correosAutorizados
    }
}
