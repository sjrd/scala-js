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

/* The CORE-MATH code is distributed under the following license
 * (MIT license, https://spdx.org/licenses/MIT).
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

import java.lang.{Double => JDouble, Long => JLong}
import java.lang.Double.{doubleToRawLongBits, longBitsToDouble}
import java.lang.IntFloatBits.Bits64._

import Utils._

object Cbrt {
  private val escale: Array[Long] = Array(
    0x3ff0000000000000L, // 1.0
    0x3ff428a2f98d728bL, // 2^(1/3)
    0x3ff965fea53d6e3dL // 2^(2/3)
  )

  /** The polynomial c0+c1*x+c2*x^2+c3*x^3 approximates x^(1/3) on [1,2]
   *  with maximal error < 9.2e-5 (attained at x=2).
   */
  private final val c0 = 0.5528234184016472
  private final val c1 = 0.5871142918266982
  private final val c2 = -0.16296967194987905
  private final val c3 = 0.02310496411078147

  private final val u0 = 0.3333333333333333
  private final val u1 = 0.2222222222222222

  private val rsc: Array[Double] =
    Array(1.0, -1.0, 0.5, -0.5, 0.25, -0.25)

  private final val offRN = 1.1102230246251565e-16
  private final val offRNPlus2eM52 = offRN + 2.220446049250313e-16

  def cr_cbrt(x: Double): Double = {
    // scalastyle:off return

    val hx = doubleToRawLongBits(x)
    var mant = mantissaBitsOf(hx)
    val sign = hx >>> 63
    var e = exponentOf(hx)

    if (builtin_expect(!isNormalExponent(e), false)) {
      // inf, nan or subnormal
      val ix = hx & ~signBit
      if (isSpecialBitPattern(ix)) {
        // 0, inf or nan
        return x
      } else {
        // subnormal
        val nz = clz(ix) - ebits
        mant = (mant << nz) & mmask
        e -= nz - 1
      }
    }

    // scalastyle:on return

    e += 3072
    val cvt1 = mant | (0x3ffL << mbits)

    val et = Integer.divideUnsigned(e, 3)
    val it = Integer.remainderUnsigned(e, 3)

    // 2^(3k+it) <= x < 2^(3k+it+1), with 0 <= it <= 3
    val zz = longBitsToDouble((cvt1 + (fromUnsignedInt32(it) << mbits)) | (sign << 63))

    // cbrt(x) = cbrt(zz)*2^(et-1365) where 1 <= |zz| < 8
    val isc = escale(it) | (sign << 63) // also assigned to cvt2.u in the C source
    val z = longBitsToDouble(cvt1)

    // cbrt(zz) = cbrt(z)*isc, where isc encodes 1, 2^(1/3) or 2^(2/3), and 1 <= z < 2
    val r = 1.0 / z
    val rr = r * rsc((it << 1) | sign.toInt)
    val z2 = z * z
    var y = c0 + (z * c1) + (z2 * (c2 + z * c3))
    var y2 = y * y
    // y is an approximation of z^(1/3)
    var h = y2 * (y * r) - 1.0
    // h determines the error between y and z^(1/3)
    y -= (h * y) * (u0 - u1 * h)
    /* The correction y -= (h*y)*(u0 - u1*h) corresponds to a cubic variant
     * of Newton's method, with the function f(y) = 1-z/y^3.
     */
    y *= longBitsToDouble(isc) // cvt2.f in the C source

    /* Now y is an approximation of zz^(1/3),
     * and rr an approximation of 1/zz. We now perform another iteration of
     * Newton-Raphson, this time with a linear approximation only.
     */

    val y2exact = DoubleDouble.multiplyFull(y, y)
    y2 = y2exact.hi
    var y2l = y2exact.lo
    // y2 + y2l = y^2 exactly
    val y3exact = DoubleDouble.multiplyFull(y2, y)
    var y3 = y3exact.hi
    var y3l = y3exact.lo + (y * y2l)
    // y3 + y3l approximates y^3 with about 106 bits of accuracy
    h = ((y3 - zz) + y3l) * rr
    var dy = h * (y * u0)
    // the approximation of zz^(1/3) is y - dy
    var y1 = y - dy
    dy = (y - y1) - dy
    /* The approximation of zz^(1/3) is now y1 + dy, where |dy| < 1/2 ulp(y)
     * (for rounding to nearest)
     */
    var ady = Math.abs(dy)
    /* For rounding to nearest, ady0 is tiny when dy is near from 1/2 ulp(1),
     * or from 3/2 ulp(1).
     */
    var ady0 = Math.abs(ady - offRN)
    var ady1 = Math.abs(ady - offRNPlus2eM52)
    if (builtin_expect(ady0 < 2.6469779601696886e-23 || ady1 < 2.6469779601696886e-23, false)) {
      val y2exactNew = DoubleDouble.multiplyFull(y1, y1)
      y2 = y2exactNew.hi
      y2l = y2exactNew.lo
      val y3exactNew = DoubleDouble.multiplyFull(y2, y1)
      y3 = y3exactNew.hi
      y3l = y3exactNew.lo + (y1 * y2l)
      h = ((y3 - zz) + y3l) * rr
      dy = h * (y1 * u0)
      y = y1 - dy
      dy = (y1 - y) - dy
      y1 = y
      ady = Math.abs(dy)
      ady0 = Math.abs(ady - offRN)
      ady1 = Math.abs(ady - offRNPlus2eM52)
      if (builtin_expect(ady0 < 3.1554436208840472e-30 || ady1 < 3.1554436208840472e-30, false)) {
        val azz = Math.abs(zz)
        if (azz == 3.2146036897957497) // ~ 0x1.79d15d0e8d59b80000000000000ffc3dp+0
          y1 = Math.copySign(3.2146036897957497, zz)
        else if (azz == 6.531417795099968) // ~ 0x1.de87aa837820e80000000000001c0f08p+0
          y1 = Math.copySign(1.86925759992312, zz)
      }
    }

    var cvt3 = doubleToRawLongBits(y1)
    cvt3 += fromUnsignedInt32(et - 342 - 1023) << 52
    val m0 = cvt3 << 30
    val m1 = m0 >> 63
    if (builtin_expect(unsigned_<=(m0 ^ m1, 1L << 30), false)) {
      val cvt4 = longBitsToDouble((doubleToRawLongBits(y1) + (1L << 15)) & 0xffffffffffff0000L)
      if (Math.abs((cvt4 - y1) - dy) < 8.673617379884035e-19 || Math.abs(zz) == 1.0)
        cvt3 = (cvt3 + (1L << 15)) & 0xffffffffffff0000L
    }

    longBitsToDouble(cvt3)
  }

}
