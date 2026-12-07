package model;

import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.util.Scanner;

@SuperBuilder
@ToString(callSuper = true)
public class Computer extends Product implements Configurable {
    private Processor processor;
    private Ram ram;

    @Override
    public void configure() {
        Scanner scanner  = new Scanner(System.in);
        System.out.println("===Conifuring computer: " + getName() + "===");
        if (this.processor != null) {
            setPrice(getPrice().subtract(this.processor.getPrice()));
        }
        if (this.ram != null) {
            setPrice(getPrice().subtract(this.ram.getPrice()));
        }
        Processor[] processors = Processor.values();
        System.out.println("Select processor:");
        for (int i = 0; i < processors.length; i++) {
            System.out.println((i + 1) + ". " + processors[i].getDisplayName() + " (" + processors[i].getPrice() + " PLN)");
        }
        System.out.print("Your choice: ");
        int cpuChoice = scanner.nextInt();
        if (cpuChoice >= 1 && cpuChoice <= processors.length) {
            this.processor = processors[cpuChoice - 1];
        }
        Ram[] rams = Ram.values();
        System.out.println("\nSelect RAM:");
        for (int i = 0; i < rams.length; i++) {
            System.out.println((i + 1) + ". " + rams[i].getSizeGb() + " GB (" + rams[i].getPrice() + " PLN)");
        }
        System.out.print("Your choice: ");
        int ramChoice = scanner.nextInt();
        if (ramChoice >= 1 && ramChoice <= rams.length) {
            this.ram = rams[ramChoice - 1];
        }
        if (this.processor != null) {
            setPrice(getPrice().add(this.processor.getPrice()));
        }
        if (this.ram != null) {
            setPrice(getPrice().add(this.ram.getPrice()));
        }
        System.out.println("\nConfiguration complete! " + getName() +
                " | CPU: " + (processor != null ? processor.getDisplayName() : "none") +
                " | RAM: " + (ram != null ? ram.getSizeGb() + " GB" : "none") +
                " | Final price: " + getPrice() + " PLN\n");
    }
}
