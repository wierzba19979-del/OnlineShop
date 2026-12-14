package repository;

import model.Electronics;

public class ElectronicsRepository extends InMemoryProductRepository<Electronics> {
    public ElectronicsRepository (){
        super(Electronics.class);
    }
}
