name := "$name$"
version := "1.1.0"

scalaVersion := "3.9.0"

Compile / scalacOptions ++= Seq(
   "-deprecation",         // Emit warning and location for usages of deprecated APIs.
   "-explain",             // Explain errors in more detail.
   "-feature",             // Emit warning and location for usages of features that should be imported explicitly.
   "-unchecked",           // Enable additional warnings where generated code depends on assumptions
   "-Werror",              // Fail the compilation if there are any warnings.
   "-source:3.9",
   "-encoding", "utf8",
)

/*
  Currently available compiler options and their meanings can be looked-up in:

  https://github.com/lampepfl/dotty/blob/main/compiler/src/dotty/tools/dotc/config/ScalaSettings.scala
*/

libraryDependencies ++= {
  val pekkoV = "2.0.0"
  val logbackClassicV = "1.6.8"
  Seq(
    "org.apache.pekko" %% "pekko-actor" % pekkoV,
    "org.apache.pekko" %% "pekko-slf4j" % pekkoV,
    //"ch.qos.logback" % "logback-classic" % "1.3.8", // for JDK ver. < 11
    "ch.qos.logback" % "logback-classic" % logbackClassicV // for Java ver. >= 11
  )
}

// Option needed for JDK >= 24, where “sun.misc.Unsafe” mechanisms were “terminally deprecated”, they will will be removed in JDK 26 (in March2026)
//run / javaOptions += "--sun-misc-unsafe-memory-access=allow"

commands ++= Seq(
  PekkoCommands.start,
  PekkoCommands.status,
  PekkoCommands.list,
  PekkoCommands.stop,
  PekkoCommands.stopAll
)

