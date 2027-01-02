package net.spectre.client.module.impl.misc.staff;

/** Short evidence labels for Spectre's existing Staff HUD. Never asserts a viewing target. */
public final class StaffRosterPresentation {
    private StaffRosterPresentation() { }
    public static String status(StaffDetectorEngine.View view) {
        if(view.nearby()&&view.invisible())return "INVISIBLE NEARBY · "+Math.round(view.distance())+"m";
        if(view.spectator())return "REPORTED SPECTATOR";
        if(view.recentSpectator())return "RECENT SPECTATOR REPORT";
        if(view.possibleHidden())return "POSSIBLE HIDDEN · SUGGESTIONS";
        if(view.online()&&!view.listed())return "UNLISTED · PRESENCE UNCERTAIN";
        if(view.nearby())return "NEARBY · "+Math.round(view.distance())+"m";
        if(view.online())return "PROFILE PRESENT";
        return view.rosterLost()?"ROSTER REMOVED · UNKNOWN":"PRESENCE UNKNOWN";
    }
}
