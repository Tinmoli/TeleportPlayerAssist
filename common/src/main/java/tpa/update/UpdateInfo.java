package tpa.update;

/** Immutable description of the newest published build reported by the update source. */
public final class UpdateInfo {
    public final String version;
    public final String downloadUrl;
    public final String gameVersion;
    public final String source;

    public UpdateInfo(String version, String downloadUrl, String gameVersion, String source) {
        this.version = version == null ? "" : version;
        this.downloadUrl = downloadUrl == null ? "" : downloadUrl;
        this.gameVersion = gameVersion == null ? "" : gameVersion;
        this.source = source == null ? "" : source;
    }

    /** Reports whether this build is newer than the version that is currently running. */
    public boolean isNewerThan(String current) {
        return VersionComparator.compare(version, current) > 0;
    }
}
