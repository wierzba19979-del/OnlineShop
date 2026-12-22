package repository;

import model.Electronics;

/** In-memory storage of electronics. */
public class ElectronicsRepository extends InMemoryProductRepository<Electronics> {
    public ElectronicsRepository (){
        super(Electronics.class);
    }
}
