import AVFoundation

/// Loops an alarm-like sound using the .playback audio session category, which bypasses
/// the silent switch (not a guaranteed Do Not Disturb bypass — Critical Alerts entitlement
/// was deliberately skipped for v1). Uses the bundled system alert sound rather than a
/// custom asset.
final class AlarmAudioPlayer {
    private var audioPlayer: AVAudioPlayer?
    private var autoStopTimer: Timer?

    func play(autoStopTimeoutMs: Int, onAutoStop: @escaping () -> Void) {
        stop()

        do {
            let session = AVAudioSession.sharedInstance()
            try session.setCategory(.playback, options: [.duckOthers])
            try session.setActive(true)

            guard let soundUrl = Bundle.main.url(forResource: "alarm_sound", withExtension: "caf")
                ?? Bundle.main.url(forResource: "alarm_sound", withExtension: "mp3") else {
                return
            }

            let player = try AVAudioPlayer(contentsOf: soundUrl)
            player.numberOfLoops = -1
            player.play()
            audioPlayer = player
        } catch {
            print("GeoAlarm: failed to play alarm sound - \(error)")
        }

        let timer = Timer.scheduledTimer(withTimeInterval: Double(autoStopTimeoutMs) / 1000.0, repeats: false) { [weak self] _ in
            self?.stop()
            onAutoStop()
        }
        autoStopTimer = timer
    }

    func stop() {
        // Deliberately does not deactivate the shared AVAudioSession here — another
        // concurrently-firing alarm's AlarmAudioPlayer instance may still be using it.
        autoStopTimer?.invalidate()
        autoStopTimer = nil
        audioPlayer?.stop()
        audioPlayer = nil
    }
}
