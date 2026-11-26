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

package org.scalajs.testsuite.javalib.lang

import org.junit.Test
import org.junit.Assert._

import java.lang.{Double => JDouble}
import java.lang.Math

import java.util.function.{DoubleBinaryOperator, DoubleUnaryOperator}

import scala.scalajs.LinkingInfo.{linkTimeIf, moduleKind, ModuleKind}

class MathFunctionsTest {
  private def failure(input: Double, expected: Double, actual: Double): Unit = {
    import JDouble.{toHexString => hex}
    fail(s"for ${hex(input)}, expected ${hex(expected)} but got ${hex(actual)}")
  }

  private def assertEqualsWithTolerance(input: Double,
      expected: Double, actual: Double, toleranceULPs: Int): Unit = {
    if (actual.equals(expected)) {
      // OK fast path; also, the only valid path for non-finite values
    } else {
      val expectedBits = JDouble.doubleToRawLongBits(expected)
      val actualBits = JDouble.doubleToRawLongBits(actual)
      val tolerated = {
        JDouble.isFinite(expected) && // finite only
        ((expectedBits < 0) == (actualBits < 0)) && // same sign, exactly
        Math.abs(actualBits - expectedBits) <= toleranceULPs.toLong
      }
      if (!tolerated)
        failure(input, expected, actual)
    }
  }

  private def assertEqualsExact(input: Double, expected: Double, actual: Double): Unit = {
    if (!actual.equals(expected))
      failure(input, expected, actual)
  }

  private def testFun1WithTolerance(fun: DoubleUnaryOperator,
      vector: Array[Double], toleranceULPs: Int): Unit = {
    val len = vector.length
    assert(len % 2 == 0)
    var i = 0
    while (i != len) {
      val input = vector(i)
      val expected = vector(i + 1)
      assertEqualsWithTolerance(input, expected, fun.applyAsDouble(input), toleranceULPs)
      i += 2
    }
  }

  private def testFun1Exact(fun: DoubleUnaryOperator, vector: Array[Double]): Unit = {
    val len = vector.length
    assert(len % 2 == 0)
    var i = 0
    while (i != len) {
      val input = vector(i)
      val expected = vector(i + 1)
      assertEqualsExact(input, expected, fun.applyAsDouble(input))
      i += 2
    }
  }

  private def testFun1(fun: DoubleUnaryOperator,
      vector: Array[Double], toleranceULPs: Int): Unit = {
    linkTimeIf(moduleKind == ModuleKind.WasmModule) {
      testFun1Exact(fun, vector)
    } {
      testFun1WithTolerance(fun, vector, toleranceULPs)
    }
  }

  @Test
  def testCbrt(): Unit =
    testFun1(Math.cbrt(_), MathFunctionsTestData.cbrt(), toleranceULPs = 1)
}
