package to.holepunch.compactEncoding

/**
 * A `Map` as a [uint] count followed by each key in [keys] and its value in [values], in the order
 * of the map. When a key repeats, its last value wins.
 *
 * Decoding throws [DecodingException] when the bytes end before the value does, or when the count
 * passes the bytes that remain, before any pair is read.
 */
public fun <K, V> record(keys: Codec<K>, values: Codec<V>): Codec<Map<K, V>> =
  object : Codec<Map<K, V>> {
    override fun preencode(state: State, value: Map<K, V>) {
      uint.preencode(state, value.size.toULong())

      for ((key, element) in value) {
        keys.preencode(state, key)
        values.preencode(state, element)
      }
    }

    override fun encode(state: State, value: Map<K, V>) {
      uint.encode(state, value.size.toULong())

      for ((key, element) in value) {
        keys.encode(state, key)
        values.encode(state, element)
      }
    }

    override fun decode(state: State): Map<K, V> {
      val count = uint.decode(state)

      state.ensureCount("record", count)

      val map = LinkedHashMap<K, V>()

      repeat(count.toInt()) { map[keys.decode(state)] = values.decode(state) }

      return map
    }
  }
