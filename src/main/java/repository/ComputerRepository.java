package repository;

import model.Computer;

/** In-memory storage of computer. */
public class ComputerRepository extends InMemoryProductRepository<Computer> {
    public ComputerRepository (){
        super(Computer.class);
    }
}
