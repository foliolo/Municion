# How fastlane reads altool's output after a TestFlight upload (AC3, specs/workflows-publicacion).
#
#   bundle exec ruby iosApp/fastlane/test/altool_upload_result_test.rb
#
# Plain assertions and exit code: minitest is not in Gemfile.lock. The output is fed through a real
# command because AltoolTransporterExecutor only parses what a spawned process prints.
require "fastlane/version"
require "fastlane_core"
require "shellwords"
require "tempfile"

# altool output from fastlane#30586 (Xcode 27.2): a stray ERROR line while cleaning up the resume
# file, then a successful upload, with exit status 0.
RESUME_FILE_ERROR_THEN_SUCCESS = <<~OUTPUT.freeze
  Running altool at path '/Applications/Xcode.app/Contents/SharedFrameworks/ContentDelivery.framework/Resources/altool'...
  2026-11-11 00:19:30.978 ERROR: [ContentDelivery.Uploader.77C4C61200] Failed to create URL for 'CDUploaderStateInfoResumeFilePath'. The file doesn't exist. (4) The file doesn't exist.
  2026-11-11 00:19:30.981  INFO: [ContentDelivery.Uploader.77C4C61200]
  ==========================================
  UPLOAD SUCCEEDED with no errors
  Transferred 11701264 bytes in 3.471 seconds (3.4MB/s, 26.968Mbps)
  ==========================================
  No errors uploading archive at '/tmp/iosApp.ipa'.
OUTPUT

# A genuine rejection: an ERROR line and no success line. Must keep failing.
REJECTED_UPLOAD = <<~OUTPUT.freeze
  Running altool at path '/Applications/Xcode.app/Contents/SharedFrameworks/ContentDelivery.framework/Resources/altool'...
  2026-11-11 00:19:30.978 ERROR: [ContentDelivery.Uploader.77C4C61200] The bundle version must be higher than the previously uploaded version. (-19210)
  UPLOAD FAILED with 1 error
OUTPUT

# Runs the executor on `altool_output`; returns whether it counted as a successful upload.
# Raises if fastlane did not read every line: on macOS a command that exits at once can lose its
# pty output (fastlane#21792), and an empty read would look like a success. The sleep keeps the
# pty open until it has been read.
def upload_succeeded?(altool_output)
  Tempfile.create(["altool", ".log"]) do |file|
    file.write(altool_output)
    file.flush
    read = []
    succeeded = FastlaneCore::AltoolTransporterExecutor.new.execute(
      "cat #{file.path.shellescape}; sleep 0.5", true
    ) { |lines| read = lines.to_a }
    expected = altool_output.lines.size
    raise "fastlane read #{read.size} of #{expected} lines" unless read.size == expected

    succeeded
  end
end

cases = {
  "AC3 resume-file ERROR followed by UPLOAD SUCCEEDED counts as success" =>
    -> { upload_succeeded?(RESUME_FILE_ERROR_THEN_SUCCESS) },
  "a rejected upload without UPLOAD SUCCEEDED still counts as failure" =>
    -> { !upload_succeeded?(REJECTED_UPLOAD) },
}

failures = cases.reject do |name, check|
  check.call
rescue StandardError => e
  warn "#{name}: #{e.message}"
  false
end.keys

puts "fastlane #{Fastlane::VERSION}"
cases.each_key { |name| puts "#{failures.include?(name) ? "FAIL" : "PASS"}: #{name}" }
exit(failures.empty? ? 0 : 1)
