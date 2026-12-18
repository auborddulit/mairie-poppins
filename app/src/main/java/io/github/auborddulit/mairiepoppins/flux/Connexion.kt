package io.github.auborddulit.mairiepoppins.flux

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** Le téléphone a-t-il accès à Internet en ce moment ? */
fun connexionDisponible(context: Context): Boolean {
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
    val capacites = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
    return capacites.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
