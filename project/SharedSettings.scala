import org.portablescala.sbtplatformdeps.PlatformDepsPlugin.autoImport._
import sbt.Def.settings
import sbt._
import sbt.Keys.libraryDependencies

object SharedSettings {

  val circeVersion = "0.14.9"

  def apply(): Seq[Def.Setting[_]] = settings(
    libraryDependencies ++= Seq(
      // paths and query strings of URLs (0.6.1, the last one on tuplez 0.4, like Laminar 17)
      "be.doeraene" %%% "url-dsl" % "0.6.1",
      // dates (LocalDate and LocalDateTime only: no time zones, so no tzdb)
      "io.github.cquiroz" %%% "scala-java-time" % "2.6.0",
      "org.scalameta" %%% "munit" % "1.0.1" % Test
    ) ++ Seq( // circe for json serialisation
      "io.circe" %%% "circe-core",
      "io.circe" %%% "circe-generic",
      "io.circe" %%% "circe-parser"
    ).map(_ % circeVersion)
  )

}
