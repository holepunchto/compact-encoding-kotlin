package to.holepunch.compactEncoding

/**
 * A `UByte` in one byte.
 *
 * Decoding throws [DecodingException] when the bytes end before the value does.
 */
public val uint8: Codec<UByte> =
  object : Codec<UByte> {
    override fun preencode(state: State, value: UByte) {
      state.end += 1
    }

    override fun encode(state: State, value: UByte) {
      state.buffer[state.start++] = value.toByte()
    }

    override fun decode(state: State): UByte {
      state.ensureRemaining("uint8", 1)

      return state.buffer[state.start++].toUByte()
    }
  }

/**
 * A `UShort` in two little-endian bytes.
 *
 * Decoding throws [DecodingException] when the bytes end before the value does.
 */
public val uint16: Codec<UShort> =
  object : Codec<UShort> {
    override fun preencode(state: State, value: UShort) {
      state.end += 2
    }

    override fun encode(state: State, value: UShort) {
      val n = value.toInt()

      state.buffer[state.start++] = n.toByte()
      state.buffer[state.start++] = (n ushr 8).toByte()
    }

    override fun decode(state: State): UShort {
      state.ensureRemaining("uint16", 2)

      val lo = state.buffer[state.start++].toUByte().toInt()
      val hi = state.buffer[state.start++].toUByte().toInt()

      return (lo or (hi shl 8)).toUShort()
    }
  }

/**
 * A `UInt` in four little-endian bytes.
 *
 * Decoding throws [DecodingException] when the bytes end before the value does.
 */
public val uint32: Codec<UInt> =
  object : Codec<UInt> {
    override fun preencode(state: State, value: UInt) {
      state.end += 4
    }

    override fun encode(state: State, value: UInt) {
      val n = value.toInt()

      state.buffer[state.start++] = n.toByte()
      state.buffer[state.start++] = (n ushr 8).toByte()
      state.buffer[state.start++] = (n ushr 16).toByte()
      state.buffer[state.start++] = (n ushr 24).toByte()
    }

    override fun decode(state: State): UInt {
      state.ensureRemaining("uint32", 4)

      var n = 0
      for (shift in 0..24 step 8) n = n or (state.buffer[state.start++].toUByte().toInt() shl shift)

      return n.toUInt()
    }
  }

/**
 * A `ULong` in eight little-endian bytes.
 *
 * Decoding throws [DecodingException] when the bytes end before the value does.
 */
public val uint64: Codec<ULong> =
  object : Codec<ULong> {
    override fun preencode(state: State, value: ULong) {
      state.end += 8
    }

    override fun encode(state: State, value: ULong) {
      for (shift in 0..56 step 8) state.buffer[state.start++] = (value shr shift).toByte()
    }

    override fun decode(state: State): ULong {
      state.ensureRemaining("uint64", 8)

      var n = 0uL
      for (shift in 0..56 step 8) n =
        n or (state.buffer[state.start++].toUByte().toULong() shl shift)

      return n
    }
  }

/**
 * A `ULong` in its shortest form: one byte up to 0xfc, otherwise a 0xfd, 0xfe or 0xff prefix
 * followed by a [uint16], [uint32] or [uint64]. Decoding accepts a longer form than the value
 * needs.
 *
 * Decoding throws [DecodingException] when the bytes end before the value does.
 */
public val uint: Codec<ULong> =
  object : Codec<ULong> {
    override fun preencode(state: State, value: ULong) {
      state.end +=
        when {
          value <= 0xfcuL -> 1
          value <= 0xffffuL -> 3
          value <= 0xffffffffuL -> 5
          else -> 9
        }
    }

    override fun encode(state: State, value: ULong) {
      if (value <= 0xfcuL) {
        state.buffer[state.start++] = value.toByte()
        return
      }

      if (value <= 0xffffuL) {
        state.buffer[state.start++] = 0xfd.toByte()
        uint16.encode(state, value.toUShort())
        return
      }

      if (value <= 0xffffffffuL) {
        state.buffer[state.start++] = 0xfe.toByte()
        uint32.encode(state, value.toUInt())
        return
      }

      state.buffer[state.start++] = 0xff.toByte()
      uint64.encode(state, value)
    }

    override fun decode(state: State): ULong {
      state.ensureRemaining("uint", 1)

      val prefix = state.buffer[state.start].toUByte().toInt()

      state.ensureRemaining("uint", uintWidth(prefix))
      state.start++

      return when (prefix) {
        0xfd -> uint16.decode(state).toULong()
        0xfe -> uint32.decode(state).toULong()
        0xff -> uint64.decode(state)
        else -> prefix.toULong()
      }
    }
  }

/**
 * A `Long`, zigzagged so that 0, -1, 1 and -2 become 0, 1, 2 and 3, and encoded as a [uint]. Every
 * `Long` is carried.
 *
 * Decoding throws [DecodingException] when the bytes end before the value does.
 */
public val int: Codec<Long> =
  object : Codec<Long> {
    override fun preencode(state: State, value: Long) {
      uint.preencode(state, zigZagEncode(value))
    }

    override fun encode(state: State, value: Long) {
      uint.encode(state, zigZagEncode(value))
    }

    override fun decode(state: State): Long = zigZagDecode(uint.decode(state))
  }

/**
 * A `Byte`, zigzagged so that 0, -1, 1 and -2 become 0, 1, 2 and 3, and encoded as a [uint8].
 *
 * Decoding throws [DecodingException] when the bytes end before the value does.
 */
public val int8: Codec<Byte> =
  signed(uint8, { zigZagEncode(it.toLong()).toUByte() }, { zigZagDecode(it.toULong()).toByte() })

/**
 * A `Short`, zigzagged so that 0, -1, 1 and -2 become 0, 1, 2 and 3, and encoded as a [uint16].
 *
 * Decoding throws [DecodingException] when the bytes end before the value does.
 */
public val int16: Codec<Short> =
  signed(uint16, { zigZagEncode(it.toLong()).toUShort() }, { zigZagDecode(it.toULong()).toShort() })

/**
 * An `Int`, zigzagged so that 0, -1, 1 and -2 become 0, 1, 2 and 3, and encoded as a [uint32].
 *
 * Decoding throws [DecodingException] when the bytes end before the value does.
 */
public val int32: Codec<Int> =
  signed(uint32, { zigZagEncode(it.toLong()).toUInt() }, { zigZagDecode(it.toULong()).toInt() })

/**
 * A `Long`, zigzagged so that 0, -1, 1 and -2 become 0, 1, 2 and 3, and encoded as a [uint64].
 *
 * Decoding throws [DecodingException] when the bytes end before the value does.
 */
public val int64: Codec<Long> = signed(uint64, { zigZagEncode(it) }, { zigZagDecode(it) })

private fun <S, U> signed(unsigned: Codec<U>, zigZag: (S) -> U, unZigZag: (U) -> S): Codec<S> =
  object : Codec<S> {
    override fun preencode(state: State, value: S) {
      unsigned.preencode(state, zigZag(value))
    }

    override fun encode(state: State, value: S) {
      unsigned.encode(state, zigZag(value))
    }

    override fun decode(state: State): S = unZigZag(unsigned.decode(state))
  }

private fun uintWidth(prefix: Int): Int =
  when (prefix) {
    0xfd -> 3
    0xfe -> 5
    0xff -> 9
    else -> 1
  }
