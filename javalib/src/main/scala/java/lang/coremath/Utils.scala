/*
 * Scala.js (https://www.scala-js.org/)
 *
 * Copyright EPFL.
 *
 * Licensed under Apache License 2.0
 * (https://www.apache.org/licenses/LICENSE-2.0).
 *
 * See the NOTICE file distributed with this work for
 * additional information regarding copyright ownership.
 */

package java.lang.coremath

import java.lang.IntFloatBits

private[coremath] object Utils {

  /** Fake function for gcc's `__builtin_expect`.
   *
   *  It does not do anything. We use it to preserve the knowledge of where
   *  they were used in the original CORE-MATH code. Should we one day
   *  implement support for Wasm branch hinting, we could make use of that
   *  knowledge.
   */
  @inline
  def builtin_expect(value: Boolean, expected: Boolean): Boolean = value

  /** Veltkamp’s splitting algorithm.
   *
   *  See https://hal.science/hal-04575249v1/document, Algorithm 3.
   *
   *  Returns a pair (xh, xl) of FP numbers such that the significand of xh
   *  fits in s-p bits, the significand of xl fits in s-1 bits, and xh + xl = x.
   */
  @inline
  private def split[I, F](x: F, s: Int)(implicit ops: IntFloatBits[I, F]): (F, F) = {
    import ops._

    val K = intToFloat((one << s) + one) // K = 2^s + 1, constant
    val γ = K * x
    val δ = x - γ
    val xh = γ + δ
    val xl = x - xh
    (xh, xl)
  }

  /** Dekker’s product.
   *
   *  See https://hal.science/hal-04575249v1/document, Algorithm 4.
   *
   *  Returns a pair (πh, πl) of FP numbers such that πh = RN(ab) and πh + πl = ab.
   */
  @inline
  def dekkerProd[I, F](a: F, b: F)(implicit ops: IntFloatBits[I, F]): (F, F) = {
    import ops._

    val p = mbits + 1
    val s = (p + 1) >>> 1 // s = ⌈p/2⌉, constant
    val (ah, al) = split(a, s)
    val (bh, bl) = split(b, s)
    val πh = a * b
    val t1 = -πh + (ah * bh)
    val t2 = t1 + (ah * bl)
    val t3 = t2 + (al * bh)
    val πl = t3 + (al * bl)
    (πh, πl)
  }
}
