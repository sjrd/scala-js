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

/** A "double-double", representing the mathematical value `x = hi + lo`.
 *
 *  A double-double is *normalized* iff `hi = RN(x)`.
 */
@inline
private[coremath] final class DoubleDouble(val hi: Double, val lo: Double)

object DoubleDouble {
  @inline
  def apply(hi: Double, lo: Double): DoubleDouble =
    new DoubleDouble(hi, lo)

  @inline
  def apply(hilo: (Double, Double)): DoubleDouble =
    new DoubleDouble(hilo._1, hilo._2)

  /** Exact product of two `Double`s into a `DoubleDouble`.
   *
   *  Returns a *normalized* double-double π such that π = ab (exactly).
   */
  @inline
  def multiplyFull(a: Double, b: Double): DoubleDouble = {
    /* If we had access to a hardware `fma`, this would be trivially implemented as
     *   val hi = a * b
     *   val lo = fma(a, b, -hi)
     * However, even Wasm does not give us access to an fma yet
     * (see https://github.com/WebAssembly/design/issues/1391)
     * so we use Dekker's product
     */
    DoubleDouble(Utils.dekkerProd(a, b))
  }
}
