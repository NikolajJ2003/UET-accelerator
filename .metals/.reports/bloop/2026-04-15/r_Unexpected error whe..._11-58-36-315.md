error id: o5EOFhwMcDZIfR90WdOFjQ==
### Bloop error:

Unexpected error when compiling root: java.nio.file.FileSystemException: <WORKSPACE>\.bloop\root\root-analysis.bin: The process cannot access the file because it is being used by another process
	at java.base/sun.nio.fs.WindowsException.translateToIOException(WindowsException.java:92)
	at java.base/sun.nio.fs.WindowsException.rethrowAsIOException(WindowsException.java:103)
	at java.base/sun.nio.fs.WindowsException.rethrowAsIOException(WindowsException.java:108)
	at java.base/sun.nio.fs.WindowsFileCopy.move(WindowsFileCopy.java:392)
	at java.base/sun.nio.fs.WindowsFileSystemProvider.move(WindowsFileSystemProvider.java:293)
	at java.base/java.nio.file.Files.move(Files.java:1432)
	at sbt.io.IO$.$anonfun$move$2(IO.scala:1128)
	at sbt.internal.io.Retry$.sbt$internal$io$Retry$$impl(Retry.scala:114)
	at sbt.internal.io.Retry$.apply(Retry.scala:58)
	at sbt.internal.io.Retry$.apply(Retry.scala:40)
	at sbt.internal.io.Retry$.apply(Retry.scala:30)
	at sbt.io.IO$.move(IO.scala:1128)
	at sbt.io.IO$.move(IO.scala:1120)
	at sbt.internal.inc.FileAnalysisStore$BinaryFileStore.set(FileAnalysisStore.scala:108)
	at bloop.Compiler$.$anonfun$persist$1(Compiler.scala:1246)
	at bloop.Compiler$.$anonfun$persist$1$adapted(Compiler.scala:1241)
	at bloop.tracing.NoopTracer$.trace(BraveTracer.scala:53)
	at bloop.Compiler$.persist(Compiler.scala:1241)
	at bloop.Compiler$.$anonfun$compile$8(Compiler.scala:539)
	at scala.runtime.java8.JFunction0$mcV$sp.apply(JFunction0$mcV$sp.java:23)
	at monix.eval.internal.TaskRunLoop$.startFull(TaskRunLoop.scala:81)
	at monix.eval.internal.TaskRestartCallback.syncOnSuccess(TaskRestartCallback.scala:101)
	at monix.eval.internal.TaskRestartCallback.onSuccess(TaskRestartCallback.scala:74)
	at monix.eval.internal.TaskShift$Register$$anon$1.run(TaskShift.scala:65)
	at monix.execution.internal.InterceptRunnable.run(InterceptRunnable.scala:27)
	at java.base/java.util.concurrent.ThreadPoolExecutor.runWorker(ThreadPoolExecutor.java:1136)
	at java.base/java.util.concurrent.ThreadPoolExecutor$Worker.run(ThreadPoolExecutor.java:635)
	at java.base/java.lang.Thread.run(Thread.java:840)
#### Short summary: 

Unexpected error when compiling root: java.nio.file.FileSystemException: <WORKSPACE>\.bloop\root\roo...