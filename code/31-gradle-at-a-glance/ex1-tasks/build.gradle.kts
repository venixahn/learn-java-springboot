// No plugin at all: just three hand-written tasks and the arrows between them.

val prepare = tasks.register("prepare") {
    doLast { println("prepare: runs first") }
}

val compileNotes = tasks.register("compileNotes") {
    dependsOn(prepare)
    doLast { println("compileNotes: needs prepare") }
}

tasks.register("greet") {
    group = "lesson"
    description = "Says hello after prepare and compileNotes."
    dependsOn(prepare, compileNotes)          // prepare is listed twice in the graph, runs once
    doLast { println("greet: hello from a task") }
}
