package to.holepunch.compactEncoding

/**
 * A `List` as a [uint] count followed by each element in [codec].
 *
 * Decoding throws [DecodingException] when the bytes end before the value does, or when the count
 * passes the bytes that remain, before any element is read.
 */
public fun <T> array(codec: Codec<T>): Codec<List<T>> =
  object : Codec<List<T>> {
    override fun preencode(state: State, value: List<T>) {
      uint.preencode(state, value.size.toULong())

      for (element in value) codec.preencode(state, element)
    }

    override fun encode(state: State, value: List<T>) {
      uint.encode(state, value.size.toULong())

      for (element in value) codec.encode(state, element)
    }

    override fun decode(state: State): List<T> {
      val count = uint.decode(state)

      state.ensureCount("array", count)

      return List(count.toInt()) { codec.decode(state) }
    }
  }
