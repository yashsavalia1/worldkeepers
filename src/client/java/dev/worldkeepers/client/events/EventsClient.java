package dev.worldkeepers.client.events;

/** Started by WorldkeepersClient. */
public final class EventsClient {
    private EventsClient() {}

    public static void init() {
        FairScreen.hook();
        WeatherClient.init();
        Prints.init();
    }
}
