package to.holepunch.compactEncoding

/**
 * A `Float` as an IEEE 754 binary32 in four little-endian bytes. A NaN decodes with its quiet bit
 * set, as compact-encoding reads it through a binary64.
 *
 * Decoding throws [DecodingException] when the bytes end before the value does.
 */
public val float32: Codec<Float> =
  object : Codec<Float> {
    override fun preencode(state: State, value: Float) {
      state.end += 4
    }

    override fun encode(state: State, value: Float) {
      uint32.encode(state, value.toRawBits().toUInt())
    }

    override fun decode(state: State): Float {
      state.ensureRemaining("float32", 4)

      val bits = uint32.decode(state).toInt()
      val value = Float.fromBits(bits)

      return if (value.isNaN()) Float.fromBits(bits or QUIET_BIT) else value
    }
  }

/**
 * A `Double` as an IEEE 754 binary64 in eight little-endian bytes.
 *
 * Decoding throws [DecodingException] when the bytes end before the value does.
 */
public val float64: Codec<Double> =
  object : Codec<Double> {
    override fun preencode(state: State, value: Double) {
      state.end += 8
    }

    override fun encode(state: State, value: Double) {
      uint64.encode(state, value.toRawBits().toULong())
    }

    override fun decode(state: State): Double {
      state.ensureRemaining("float64", 8)

      return Double.fromBits(uint64.decode(state).toLong())
    }
  }

private const val QUIET_BIT = 0x00400000
