package model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

@SuperBuilder
@Getter
@Setter
@ToString(callSuper = true)
public class Smartphone extends Product implements Configurable{
    private PhoneColor color;
    private BatteryCapacity batteryCapacity;
    @Builder.Default
    private List<Accessory> accessories = new ArrayList<>();

    @Override
    public void configure() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Configuring smartphone: " + getName() + " ===");

        // Subtract previously selected options before reconfiguring
        if (this.batteryCapacity != null) {
            setPrice(getPrice().subtract(this.batteryCapacity.getPrice()));
        }
        if (this.accessories != null && !this.accessories.isEmpty()) {
            for (Accessory accessory : this.accessories) {
                setPrice(getPrice().subtract(accessory.getPrice()));
            }
            this.accessories.clear();
        } else {
            this.accessories = new ArrayList<>();
        }

        // 1. Select color
        PhoneColor[] colors = PhoneColor.values();
        System.out.println("Select color:");
        for (int i = 0; i < colors.length; i++) {
            System.out.println((i + 1) + ". " + colors[i].getDisplayName());
        }
        System.out.print("Your choice: ");
        int colorChoice = scanner.nextInt();
        if (colorChoice >= 1 && colorChoice <= colors.length) {
            this.color = colors[colorChoice - 1];
        }

        // 2. Select battery capacity
        BatteryCapacity[] batteries = BatteryCapacity.values();
        System.out.println("\nSelect battery capacity:");
        for (int i = 0; i < batteries.length; i++) {
            System.out.println((i + 1) + ". " + batteries[i].getCapacityMah() + " mAh (" + batteries[i].getPrice() + " PLN)");
        }
        System.out.print("Your choice: ");
        int batteryChoice = scanner.nextInt();
        if (batteryChoice >= 1 && batteryChoice <= batteries.length) {
            this.batteryCapacity = batteries[batteryChoice - 1];
            setPrice(getPrice().add(this.batteryCapacity.getPrice()));
        }

        // 3. Select additional accessories (multiple choice)
        Accessory[] availableAccessories = Accessory.values();
        while (true) {
            System.out.println("\nSelect an accessory to add (0 to finish):");
            for (int i = 0; i < availableAccessories.length; i++) {
                Accessory acc = availableAccessories[i];
                System.out.println((i + 1) + ". " + acc.getDisplayName() + " (" + acc.getPrice() + " PLN)");
            }
            System.out.println("0. Done adding accessories");
            System.out.print("Your choice: ");

            int accChoice = scanner.nextInt();
            if (accChoice == 0) {
                break;
            }
            if (accChoice >= 1 && accChoice <= availableAccessories.length) {
                Accessory selected = availableAccessories[accChoice - 1];
                this.accessories.add(selected);
                setPrice(getPrice().add(selected.getPrice()));
                System.out.println("Added: " + selected.getDisplayName());
            } else {
                System.out.println("Invalid option, try again.");
            }
        }

        System.out.println("\nConfiguration complete! " + getName() +
                " | Color: " + (color != null ? color.getDisplayName() : "none") +
                " | Battery: " + (batteryCapacity != null ? batteryCapacity.getCapacityMah() + " mAh" : "none") +
                " | Accessories: " + accessories.size() +
                " | Final price: " + getPrice() + " PLN\n");
    }
}
