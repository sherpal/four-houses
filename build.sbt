import scala.sys.process.Process

import sbt.Keys._
import sbtcrossproject.CrossPlugin.autoImport.{crossProject, CrossType}

name := "Four Houses Cup"

version := "0.1"

ThisBuild / scalaVersion := "3.9.0"

val scalaCompilerOptions = List(
  "-deprecation",
  "-feature",
  "-Werror",
  "-Wunused:linted",
  "-unchecked",
  "-language:higherKinds",
  "-language:implicitConversions"
)

ThisBuild / scalacOptions := scalaCompilerOptions

inThisBuild(
  List(
    semanticdbEnabled := true // enable SemanticDB
  )
)

/** Code that does not depend on the browser (compiled for the JVM too, e.g. to test it there). */
lazy val `shared` = crossProject(JSPlatform, JVMPlatform)
  .crossType(CrossType.Pure)
  .settings(
    SharedSettings()
  )

/** The app, in the browser: Laminar and UI5's web components, packaged by Vite (see
  * frontend/vite.config.js). Vite's index.html loads the linker's output of the mode it runs in
  * (`%MODE%`): `frontend/fastLinkJS` for `npm run dev`, `frontend/fullLinkJS` for `npm run build`.
  */
lazy val frontend = project
  .in(file("./frontend"))
  .enablePlugins(ScalaJSPlugin)
  .settings(
    scalaJSUseMainModuleInitializer := true,
    scalaJSLinkerConfig ~= (_.withModuleKind(ModuleKind.ESModule)),
    Compile / fastLinkJS / scalaJSLinkerOutputDirectory :=
      baseDirectory.value / "target" / "development",
    Compile / fullLinkJS / scalaJSLinkerOutputDirectory :=
      baseDirectory.value / "target" / "production",
    libraryDependencies ++= List(
      "com.raquo"   %%% "laminar"            % "17.2.1",
      "be.doeraene" %%% "web-components-ui5" % "2.27.0"
    )
  )
  .dependsOn(`shared`.js)

val buildFrontend =
  taskKey[Unit]("Links the frontend in prod mode and packages it with Vite, in frontend/dist")

Global / buildFrontend := {
  (frontend / Compile / fullLinkJS).value

  val dir = (ThisBuild / baseDirectory).value / "frontend"

  def npm(args: String*): Unit = {
    val exit = Process(Utils.npm +: args, cwd = dir).run().exitValue()
    if (exit != 0) throw new IllegalStateException(s"npm ${args.mkString(" ")} failed (see above)")
  }

  npm("ci")
  npm("run", "build")

  // GitHub Pages serves it for the paths it does not know
  IO.copyFile(dir / "dist" / "index.html", dir / "dist" / "404.html")
}
