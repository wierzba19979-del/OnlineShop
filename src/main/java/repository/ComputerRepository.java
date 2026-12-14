package repository;

import model.Computer;

public class ComputerRepository extends InMemoryProductRepository<Computer> {
    public ComputerRepository (){
        super(Computer.class);
    }
}
