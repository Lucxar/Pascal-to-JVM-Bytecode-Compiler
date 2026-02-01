package com.wiegand.luca;

import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.ParseTree;


import java.io.*;
import java.nio.file.*;

/** STuPS Pascal Compiler - Hauptklasse. */
public class StupsCompiler {

    private static final String JASMIN_OUTPUT_DIR = "output/jasmin";
    private static final String CLASS_OUTPUT_DIR = "output/classes";

    private static boolean debugMode = false;

    public static void main(String[] args) {
        if (args.length < 2) {
            printUsage();
            return;
        }

        String mode = null;
        String filename = null;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];

            if (arg.equals("-debug")) {
                debugMode = true;
            } else if (arg.equals("-compile") || arg.equals("-liveness") || arg.equals("-constants")) {
                mode = arg;
                if (i + 1 < args.length && !args[i + 1].startsWith("-")) {
                    filename = args[i + 1];
                    i++;
                }
            }
        }

        if (mode == null || filename == null) {
            printUsage();
            return;
        }

        switch (mode) {
            case "-compile":
                runCompile(filename);
                break;
            case "-liveness":
                runLiveness(filename);
                break;
            case "-constants":
                runConstants(filename);
                break;
            default:
                printUsage();
        }
    }

    private static void printUsage() {
        System.out.println("STuPS Pascal Compiler - Phase 2");
        System.out.println();
        System.out.println("Usage:");
        System.out.println("  java StupsCompiler -compile <filename.pas>   Full compilation to JVM bytecode");
        System.out.println("  java StupsCompiler -liveness <filename.pas>  Liveness analysis (outputs register count)");
        System.out.println("  java StupsCompiler -constants <filename.pas> Constant propagation (bonus)");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  -debug    Enable debug output");
    }

    private static void runCompile(String filename) {
        try {
            ParseTree tree = parseAndTypeCheck(filename);
            if (tree == null) {
                return;
            }

            File sourceFile = new File(filename);
            String programName = stripExtension(sourceFile.getName());

            Path jasminDir = Paths.get(JASMIN_OUTPUT_DIR);
            Path classDir = Paths.get(CLASS_OUTPUT_DIR);
            Files.createDirectories(jasminDir);
            Files.createDirectories(classDir);

            if (debugMode) {
                System.out.println("Generating Jasmin code for: " + programName);
            }

            String jasminCode = new CodeGenVisitor(programName).generate(tree);

            Path jasminFile = jasminDir.resolve(programName + ".j");
            Files.writeString(jasminFile, jasminCode);

            if (debugMode) {
                System.out.println("=== Generated Jasmin Code ===");
                System.out.println(jasminCode);
                System.out.println("=== End Jasmin Code ===");
                System.out.println("Jasmin file written: " + jasminFile);
            }

            boolean success = runJasminAssembler(jasminFile.toString(), classDir.toString());

            if (success) {
                if (debugMode) {
                    System.out.println("Class file generated: " + classDir.resolve(programName + ".class"));
                    System.out.println("Compilation successful!");
                }
            } else {
                System.out.println("Jasmin assembly failed.");
            }

        } catch (CompilationException e) {
            System.out.println(e.getMessage());
        } catch (IOException e) {
            System.out.println("IO Error: " + e.getMessage());
        }
    }

    private static void runLiveness(String filename) {
        try {
            ParseTree tree = parseAndTypeCheck(filename);
            if (tree == null) {
                return;
            }

            File sourceFile = new File(filename);
            String programName = stripExtension(sourceFile.getName());

            CodeGenVisitor visitor = new CodeGenVisitor(programName, true, true);
            visitor.generate(tree);

            com.wiegand.luca.cfg.LivenessAnalyzer analyzer = new com.wiegand.luca.cfg.LivenessAnalyzer();

            com.wiegand.luca.cfg.ControlFlowGraph cfg = analyzer.buildCFG(visitor.getIR());

            analyzer.computeLiveness(cfg);

            int registers = analyzer.countRegisters(cfg);

            System.out.println("Registers: " + registers);

        } catch (CompilationException e) {
            System.out.println(e.getMessage());
        }
    }

    private static void runConstants(String filename) {
        try {
            ParseTree tree = parseAndTypeCheck(filename);
            if (tree == null) {
                return;
            }

            PascalParser.ProgramContext program = (PascalParser.ProgramContext) tree;
            ConstantPropagationAnalyzer analyzer = new ConstantPropagationAnalyzer();
            String output = analyzer.analyze(program);
            System.out.println(output);

        } catch (CompilationException e) {
            System.out.println(e.getMessage());
        }
    }

    private static ParseTree parseAndTypeCheck(String filename) throws CompilationException {
        try {
            CharStream input = CharStreams.fromFileName(filename);

            PascalLexer lexer = new PascalLexer(input);
            lexer.removeErrorListeners();
            lexer.addErrorListener(new BaseErrorListener() {
                @Override
                public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol,
                        int line, int charPositionInLine,
                        String msg, RecognitionException e) {
                    throw new RuntimeException("Parse Error: Line " + line + ":" + charPositionInLine + " " + msg);
                }
            });

            CommonTokenStream tokens = new CommonTokenStream(lexer);

            PascalParser parser = new PascalParser(tokens);
            parser.removeErrorListeners();
            parser.addErrorListener(new BaseErrorListener() {
                @Override
                public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol,
                        int line, int charPositionInLine,
                        String msg, RecognitionException e) {
                    throw new RuntimeException("Parse Error: Line " + line + ":" + charPositionInLine + " " + msg);
                }
            });

            ParseTree tree = parser.program();

            File f = new File(filename);
            String expectedName = stripExtension(f.getName());

            new TypeCheckVisitor(expectedName).visit(tree);

            return tree;

        } catch (IOException e) {
            throw new CompilationException("Error reading file: " + e.getMessage());
        } catch (RuntimeException e) {
            throw new CompilationException(e.getMessage() != null ? e.getMessage() : "Error");
        }
    }

    private static boolean runJasminAssembler(String jasminFile, String outputDir) {
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "java", "-jar", "libs/jasmin.jar",
                    "-d", outputDir,
                    jasminFile);
            pb.inheritIO();
            Process process = pb.start();
            int exitCode = process.waitFor();

            return exitCode == 0;

        } catch (Exception e) {
            System.out.println("Error running Jasmin: " + e.getMessage());
            if (debugMode) {
                e.printStackTrace(System.out);
            }
            return false;
        }
    }

    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return (dot >= 0) ? name.substring(0, dot) : name;
    }

    private static class CompilationException extends Exception {
        public CompilationException(String message) {
            super(message);
        }
    }
}
