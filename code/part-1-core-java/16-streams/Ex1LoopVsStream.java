// Exercise 1: the same job written as a loop and as a stream pipeline
// (source -> filter -> map -> sorted -> toList). The stream doesn't change
// its source, and toList() returns an unmodifiable list.
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

record Ex1Student(String name, int score) { }

public class Ex1LoopVsStream {
    public static void main(String[] args) {
        List<Ex1Student> students = List.of(
                new Ex1Student("Mia", 91), new Ex1Student("Leo", 58),
                new Ex1Student("Ava", 77), new Ex1Student("Sam", 84),
                new Ex1Student("Zoe", 49));

        // The loop: say HOW, step by step.
        List<String> loopResult = new ArrayList<>();
        for (Ex1Student s : students) {
            if (s.score() >= 60) {
                loopResult.add(s.name().toUpperCase());
            }
        }
        Collections.sort(loopResult);
        System.out.println("loop:   " + loopResult);

        // The stream: say WHAT, as a pipeline.
        List<String> streamResult = students.stream()      // source
                .filter(s -> s.score() >= 60)              // intermediate
                .map(s -> s.name().toUpperCase())          // intermediate
                .sorted()                                  // intermediate
                .toList();                                 // terminal
        System.out.println("stream: " + streamResult);
        System.out.println("equal lists? " + loopResult.equals(streamResult));
        System.out.println("source unchanged: " + students.size() + " students, first "
                + students.get(0).name());

        try {
            streamResult.add("MAX");
        } catch (UnsupportedOperationException e) {
            System.out.println("toList().add -> " + e);
        }

        long passed = students.stream().filter(s -> s.score() >= 60).count();
        System.out.println("passed: " + passed + " of " + students.size());
    }
}
