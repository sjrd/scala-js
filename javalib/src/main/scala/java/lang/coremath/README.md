# Port of CORE-MATH functions for `java.lang.Math`

This directory contains the implementations of floating-point routines in `java.lang.Math`.
They are ported from [the CORE-MATH project](https://core-math.gitlabpages.inria.fr/), a library of *correctly rounded* math functions.
The library is distributed under the MIT license, which therefore applies to files in this directory.

Test code is in `MathFunctionsTest.scala` in the test suite.
It uses the test inputs of CORE-MATH, as preprocessed by [the Java port](https://github.com/ntysdd/core-math-java).
The core repo only lists *inputs* in its committed test files, and compares against another (slower) library to test itself.
The Java port conveniently computes the results and commits them, so we use those.

Reference commits from upstream are

* https://gitlab.inria.fr/core-math/core-math/-/tree/b464d7d0280f4c5091b8d2fff80b6cb03ab1d37f
* https://github.com/ntysdd/core-math-java/tree/v0.1.0

All functions are taken from the `binary64` implementations, as they apply to `Double`s.
Only the round-to-nearest, ties-to-even rounding mode is supported by the JDK.
Therefore, we specialized the implementations for that rounding mode, and removed any code related to detecting the applicable rounding mode.
