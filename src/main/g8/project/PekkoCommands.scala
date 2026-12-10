
import sbt.*
import sbt.Keys.*
import sbt.complete.DefaultParsers.*
import scala.jdk.CollectionConverters.*
import java.io.File

object PekkoCommands:

  private val processes =
    scala.collection.mutable.LinkedHashMap.empty[String, java.lang.Process]

  private def javaExecutable: File =
    val name =
      if sys.props("os.name").toLowerCase.contains("win") then "java.exe"
      else "java"

    new File(new File(sys.props("java.home"), "bin"), name)

  val start = Command("peStart")(
    state =>
      val (_, mains) =
        Project.extract(state).runTask(
          Compile / discoveredMainClasses,
          state
        )

      val mainParser =
        token(Space ~> StringBasic.examples(mains.toSet))

      mainParser.? ~ (Space ~> spaceDelimited("<arg>")).?
  ) { (state, parsed) =>

    parsed match
      case mainClassOpt ~ extraArgsOpt =>
        mainClassOpt match
          case None =>
            println("Usage: peStart <main-class> [args]")
            state

          case Some(mainClass) =>
            val args =
              mainClass +: extraArgsOpt.getOrElse(Seq.empty)

            val (s1, _) =
              Project.extract(state).runTask(Compile / compile, state)

            val (s2, cp) =
              Project.extract(s1).runTask(Compile / fullClasspath, s1)

            val converter = Project.extract(s2).get(fileConverter)

            val classpath =
              cp.map(entry =>
                converter.toPath(entry.data).toAbsolutePath.toString
              ).mkString(File.pathSeparator)

            val command =
              Seq(
                javaExecutable.getAbsolutePath,
                "-cp",
                classpath,
                mainClass
              ) ++ args.tail

            val process =
              new java.lang.ProcessBuilder(command.asJava)
                .directory(Project.extract(s2).get(baseDirectory))
                .redirectErrorStream(true)
                .start()

            val pid = process.pid().toString
            processes.put(pid, process)

            val outputThread = new Thread(() =>
              val source =
                scala.io.Source.fromInputStream(process.getInputStream)

              try
                source.getLines().foreach { line =>
                  println(s"[\$mainClass] \$line")
                }
              finally
                source.close()
            )

            outputThread.setDaemon(true)
            outputThread.start()

            println(s"Started \$mainClass, PID=\$pid")
            s2
  }
  
  val status = Command.command("peStatus") { state =>
    if processes.isEmpty then
      println("No applications have been started.")
    else
      processes.foreach { (pid, process) =>
        val status =
          if process.isAlive then
            "RUNNING"
          else
            s"STOPPED (exit code: \${process.exitValue()})"

        println(s"PID=\$pid | \$status")
      }

    state
  }

  val list = Command.command("peList") { state =>
    processes.filterInPlace((_, process) => process.isAlive)

    if processes.isEmpty then
      println("No running applications.")
    else
      processes.foreach { (pid, process) =>
        println(s"PID=\$pid")
      }

    state
  }

  private def terminateProcess(pid: String, process: java.lang.Process): Unit =
    println(s"Stopping PID=\$pid")

    process.destroy()

    if !process.waitFor(3, java.util.concurrent.TimeUnit.SECONDS) then
      println(s"Force stopping PID=\$pid")
      process.destroyForcibly()
      process.waitFor(1, java.util.concurrent.TimeUnit.SECONDS)

    processes.remove(pid)

  val stop = Command.command("peStop") { state =>
    processes.filterInPlace((_, process) => process.isAlive)

    processes.lastOption match
      case Some((pid, process)) =>
        terminateProcess(pid, process)

      case None =>
        println("No running applications.")

    state
  }

  val stopAll = Command.command("peStopAll") { state =>
    processes.filterInPlace((_, process) => process.isAlive)

    val running = processes.toList.reverse

    if running.isEmpty then
      println("No running applications.")
    else
      running.foreach { (pid, process) =>
        terminateProcess(pid, process)
      }

    state
  }
