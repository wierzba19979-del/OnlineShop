package repository;

import model.Smartphone;

public class SmartphoneRepository extends InMemoryProductRepository<Smartphone> {
    public SmartphoneRepository(){
        super(Smartphone.class);
    }
}
