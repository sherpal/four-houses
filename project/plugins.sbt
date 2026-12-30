val scalaJSVersion = "1.22.0"

addSbtPlugin("org.portable-scala" % "sbt-scalajs-crossproject" % "1.0.0")
addSbtPlugin("org.scala-js"       % "sbt-scalajs"              % scalaJSVersion)
addSbtPlugin("org.scalameta"      % "sbt-scalafmt"             % "2.0.0")
addSbtPlugin("ch.epfl.scala"      % "sbt-scalafix"             % "0.14.9")
