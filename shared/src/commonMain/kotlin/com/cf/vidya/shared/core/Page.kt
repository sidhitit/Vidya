package com.cf.vidya.shared.core

/** One page of a longer list. [nextCursor] fetches the next page; null when this was the last one. */
data class Page<T>(val items: List<T>, val nextCursor: String?)
