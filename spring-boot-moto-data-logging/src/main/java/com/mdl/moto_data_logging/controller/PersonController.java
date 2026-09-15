package com.mdl.moto_data_logging.controller;

import com.mdl.moto_data_logging.model.Person;
import com.mdl.moto_data_logging.repositories.PersonRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class PersonController {
    // if you don't use autowired annotation, you have to manually configure the constructor
    @Autowired
    private PersonRepo personRepo;

    /*
    // does not return value added
    @PostMapping("/addPerson")
    public void createPerson(@RequestBody Person person) {
        personRepo.save(person);
    }
    */

    // add person to DB, and returns person details you added
    @PostMapping("/addPerson")
    public ResponseEntity<Person> createPerson(@RequestBody Person person) {
        Person response = personRepo.save(person);
        return ResponseEntity.ok(response);
    }

    // add list of persons to DB, returns person details you added
    @PostMapping("/addPersons")
    public List<Person> createPersons(@RequestBody List<Person> persons) {

        return personRepo.saveAll(persons);
    }

    // fetch data, return list of objects of persons
    @GetMapping("/fetchall")
    public List<Person> getAllPerson() {
        List<Person> personList = personRepo.findAll();
        return personList;
    }

    // fetch by id
    @GetMapping("/fetchById/{id}")
    public Person getPersonById(@PathVariable Long id) {
        Person person = personRepo.findById(id).orElse(null);
        return person;
    }

    // put (update) by ID
    @PutMapping("/update/{id}")
    public Person updatePerson(@PathVariable Long id, @RequestBody Person updatedData) {
        Person existingData = personRepo.findById(id).orElse(null);
        if(existingData!=null) {
            //update logic
            existingData.setName(updatedData.getName());
            existingData.setEmail(updatedData.getEmail());
            personRepo.save(existingData);
            return existingData;
        } else {
            return null;
        }
    }

    // delete
    @DeleteMapping("/delete/{id}")
    public Person deletePerson(@PathVariable Long id) {
        Person existingData = personRepo.findById(id).orElse(null);
        if (existingData!=null) {
            //delete logic
            personRepo.delete(existingData);
            return existingData;
        } else {
            return null;
        }
    }





}
