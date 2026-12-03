package com.datastraw.rosteriq.demo;

import static com.datastraw.rosteriq.demo.SampleOperations.Calendar.ALWAYS_OPEN;
import static com.datastraw.rosteriq.demo.SampleOperations.Calendar.HOLIDAYS_OFF;
import static com.datastraw.rosteriq.demo.SampleOperations.Calendar.SUNDAYS_AND_HOLIDAYS_OFF;
import static com.datastraw.rosteriq.demo.SampleOperations.Process.CART;
import static com.datastraw.rosteriq.demo.SampleOperations.Process.DELIVERY;
import static com.datastraw.rosteriq.demo.SampleOperations.Process.RETENTION;
import static com.datastraw.rosteriq.demo.SampleOperations.Process.RETURNS;
import static com.datastraw.rosteriq.demo.SampleOperations.Process.SUPPORT;
import static com.datastraw.rosteriq.demo.SampleOperations.Team.CARE;
import static com.datastraw.rosteriq.demo.SampleOperations.Team.FULFILLMENT;
import static com.datastraw.rosteriq.demo.SampleOperations.Team.GROWTH;

import java.util.List;

final class SampleOperations {
    private SampleOperations() {}

    enum Calendar {
        ALWAYS_OPEN, HOLIDAYS_OFF, SUNDAYS_AND_HOLIDAYS_OFF
    }

    enum Process {
        SUPPORT("CS", "Customer Support", "Handle customer questions and escalations."),
        CART("ACC", "Abandoned Cart Recovery", "Follow up on incomplete checkouts."),
        DELIVERY("NDR", "Non-Delivery Reports", "Investigate failed delivery attempts and coordinate retries."),
        RETENTION("RET", "Customer Retention", "Support renewals and repeat orders."),
        RETURNS("RMA", "Returns and Refunds", "Manage return requests, exchanges and refunds.");

        final String code;
        final String title;
        final String description;

        Process(String code, String title, String description) {
            this.code = code;
            this.title = title;
            this.description = description;
        }
    }

    enum Team {
        CARE("Customer Care", "Customer enquiries, escalations and returns."),
        GROWTH("Commerce Growth", "Checkout recovery, retention and subscription support."),
        FULFILLMENT("Delivery Operations", "Failed deliveries, returns and order exceptions.");

        final String title;
        final String description;

        Team(String title, String description) {
            this.title = title;
            this.description = description;
        }
    }

    record Person(String firstName, String lastName, Team team) {}

    record Client(String name, String industry, Process primary, Calendar primaryCalendar,
            Process secondary, Calendar secondaryCalendar) {}

    // Fictional names and reserved email domains keep the examples safe to share.
    static final List<Person> PEOPLE = List.of(
            new Person("Aanya", "Mehta", CARE), new Person("Ishaan", "Rao", GROWTH),
            new Person("Kavya", "Shah", FULFILLMENT), new Person("Rohan", "Batra", CARE),
            new Person("Diya", "Menon", CARE), new Person("Neil", "Kapoor", GROWTH),
            new Person("Mira", "Nair", GROWTH), new Person("Aditya", "Sen", FULFILLMENT),
            new Person("Tara", "Iyer", CARE), new Person("Arjun", "Sethi", FULFILLMENT),
            new Person("Nisha", "Jain", CARE), new Person("Kabir", "Khanna", GROWTH),
            new Person("Leena", "Das", FULFILLMENT), new Person("Veer", "Malik", CARE),
            new Person("Anika", "Reddy", CARE), new Person("Dev", "Bose", GROWTH),
            new Person("Zoya", "Dutta", FULFILLMENT), new Person("Reyansh", "Gill", GROWTH),
            new Person("Pia", "Saxena", FULFILLMENT), new Person("Yash", "Bansal", CARE),
            new Person("Simran", "Arora", CARE), new Person("Dhruv", "Patel", CARE),
            new Person("Myra", "Chopra", CARE), new Person("Aarav", "Sharma", GROWTH),
            new Person("Sana", "Khan", GROWTH), new Person("Ira", "Bhat", GROWTH),
            new Person("Nikhil", "Verma", GROWTH), new Person("Riya", "Dey", FULFILLMENT),
            new Person("Vikram", "Joshi", FULFILLMENT), new Person("Anvi", "Desai", FULFILLMENT),
            new Person("Samir", "Suri", FULFILLMENT), new Person("Neha", "Agarwal", FULFILLMENT));

    static final List<Client> CLIENTS = List.of(
            new Client("Morrow & Loom", "Home textiles", SUPPORT, ALWAYS_OPEN, CART, HOLIDAYS_OFF),
            new Client("Juniper Apothecary", "Skincare", CART, ALWAYS_OPEN, DELIVERY, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Coppertrail Pantry", "Packaged foods", DELIVERY, SUNDAYS_AND_HOLIDAYS_OFF, SUPPORT, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Fern Basin Living", "Homeware", SUPPORT, SUNDAYS_AND_HOLIDAYS_OFF, RETURNS, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Threadhaven Studio", "Apparel", RETURNS, SUNDAYS_AND_HOLIDAYS_OFF, SUPPORT, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Wildmint Roasters", "Specialty coffee", RETENTION, SUNDAYS_AND_HOLIDAYS_OFF, CART, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Pebble & Grain", "Nutrition", CART, SUNDAYS_AND_HOLIDAYS_OFF, RETENTION, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Oakrelay Kitchen", "Kitchenware", DELIVERY, SUNDAYS_AND_HOLIDAYS_OFF, RETURNS, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Little Kite Press", "Stationery", SUPPORT, SUNDAYS_AND_HOLIDAYS_OFF, RETURNS, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Harbor Hound", "Pet supplies", DELIVERY, ALWAYS_OPEN, SUPPORT, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Cedar Key Audio", "Electronics", SUPPORT, SUNDAYS_AND_HOLIDAYS_OFF, RETURNS, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Ripple Grove Tea", "Beverages", CART, SUNDAYS_AND_HOLIDAYS_OFF, RETENTION, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Mossline Tools", "Gardening", DELIVERY, SUNDAYS_AND_HOLIDAYS_OFF, RETURNS, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Daylark Paper", "Office supplies", SUPPORT, SUNDAYS_AND_HOLIDAYS_OFF, CART, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Serein Bathworks", "Personal care", SUPPORT, SUNDAYS_AND_HOLIDAYS_OFF, RETURNS, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Northbank Cocoa", "Confectionery", CART, HOLIDAYS_OFF, RETENTION, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Marigold Carry", "Travel accessories", DELIVERY, SUNDAYS_AND_HOLIDAYS_OFF, RETURNS, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Sunroom Sips", "Drinkware", CART, SUNDAYS_AND_HOLIDAYS_OFF, RETENTION, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Alder Mile Goods", "Outdoor equipment", DELIVERY, SUNDAYS_AND_HOLIDAYS_OFF, SUPPORT, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Stonefinch Shades", "Eyewear", SUPPORT, SUNDAYS_AND_HOLIDAYS_OFF, RETURNS, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Ivory Spindle", "Home furnishings", SUPPORT, ALWAYS_OPEN, RETURNS, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Brightleaf Box", "Subscription kits", CART, ALWAYS_OPEN, RETENTION, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Golden Tern Fitness", "Fitness gear", CART, HOLIDAYS_OFF, RETENTION, SUNDAYS_AND_HOLIDAYS_OFF),
            new Client("Banyan Circuit", "Consumer electronics", DELIVERY, ALWAYS_OPEN, RETURNS, HOLIDAYS_OFF),
            new Client("Valecrest Bicycles", "Cycling", DELIVERY, HOLIDAYS_OFF, SUPPORT, SUNDAYS_AND_HOLIDAYS_OFF));
}
