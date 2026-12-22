package repository;

import model.Smartphone;

/** In-memory storage of smartphone. */
public class SmartphoneRepository extends InMemoryProductRepository<Smartphone> {
    public SmartphoneRepository(){
        super(Smartphone.class);
    }
}
