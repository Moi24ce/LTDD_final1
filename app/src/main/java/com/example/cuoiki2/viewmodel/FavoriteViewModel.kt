package com.example.cuoiki2.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData

class FavoriteViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val favoriteIds = MutableLiveData<MutableSet<Int>>(loadPersistedIds())

    private fun loadPersistedIds(): MutableSet<Int> {
        val raw = prefs.getStringSet(KEY_FAV_IDS, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toMutableSet()
    }

    private fun persist(ids: Set<Int>) {
        prefs.edit()
            .putStringSet(KEY_FAV_IDS, ids.map { it.toString() }.toSet())
            .apply()
    }

    fun toggle(productId: Int) {
        val set = (favoriteIds.value ?: mutableSetOf()).toMutableSet()
        if (productId in set) set.remove(productId) else set.add(productId)
        persist(set)
        favoriteIds.value = set
    }

    fun isFavorite(productId: Int) = favoriteIds.value?.contains(productId) == true

    companion object {
        private const val PREFS_NAME = "coffee_world_favorites"
        private const val KEY_FAV_IDS = "favorite_product_ids"
    }
}
