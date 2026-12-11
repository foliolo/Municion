# R8 rules of the :androidApp shell (release only; debug builds without R8).
# Libraries ship their own consumer rules and the rules that protect :shared code live in
# shared/consumer-rules.pro, so this file only holds what the shell needs. Every rule says why it
# exists; check changes with the r8-analyzer skill and scripts/r8-guard.sh (specs/r8-release).

# Keeps source file names and line numbers so Crashlytics and Play show the line of each frame
# once the uploaded mapping retraces it. It costs no optimization.
-keepattributes SourceFile,LineNumberTable
