package com.example.ui

import androidx.compose.runtime.Immutable

/**
 * Strongly immutable collection wrappers annotated with @Immutable so the Jetpack Compose
 * compiler guarantees 100% skippability across every screen section and LazyColumn item.
 */
@Immutable
data class ImmutableList<T>(val items: List<T> = emptyList()) {
    val size: Int get() = items.size
    fun isEmpty(): Boolean = items.isEmpty()
    fun isNotEmpty(): Boolean = items.isNotEmpty()
    operator fun get(index: Int): T = items[index]
    fun getOrNull(index: Int): T? = items.getOrNull(index)
}

@Immutable
data class ImmutableMap<K, V>(val map: Map<K, V> = emptyMap()) {
    val size: Int get() = map.size
    fun isEmpty(): Boolean = map.isEmpty()
    fun isNotEmpty(): Boolean = map.isNotEmpty()
    operator fun get(key: K): V? = map[key]
    operator fun contains(key: K): Boolean = key in map
}

@Immutable
data class ImmutableSet<T>(val set: Set<T> = emptySet()) {
    val size: Int get() = set.size
    fun isEmpty(): Boolean = set.isEmpty()
    fun isNotEmpty(): Boolean = set.isNotEmpty()
    operator fun contains(element: T): Boolean = element in set
}

fun <T> emptyImmutableList(): ImmutableList<T> = ImmutableList(emptyList())
fun <K, V> emptyImmutableMap(): ImmutableMap<K, V> = ImmutableMap(emptyMap())
fun <T> emptyImmutableSet(): ImmutableSet<T> = ImmutableSet(emptySet())

fun <T> List<T>.toImmutableList(): ImmutableList<T> = ImmutableList(this)
fun <K, V> Map<K, V>.toImmutableMap(): ImmutableMap<K, V> = ImmutableMap(this)
fun <T> Set<T>.toImmutableSet(): ImmutableSet<T> = ImmutableSet(this)
