ThisBuild / scalaVersion := "2.13.12"

lazy val root = (project in file("."))
  .settings(
    name := "AES-GCM_module",
    version := "0.1.0",
    libraryDependencies ++= Seq(
      "org.chipsalliance" %% "chisel" % "6.0.0",
      "edu.berkeley.cs" %% "chiseltest" % "6.0.0" % "test",
      "org.scalatest" %% "scalatest" % "3.2.16" % "test"
    ),
    scalacOptions ++= Seq(
      "-language:reflectiveCalls",
      "-deprecation",
      "-feature",
      "-Xcheckinit",
      "-Ymacro-annotations"
    ),
    addCompilerPlugin("org.chipsalliance" % "chisel-plugin" % "6.0.0" cross CrossVersion.full)
  )
