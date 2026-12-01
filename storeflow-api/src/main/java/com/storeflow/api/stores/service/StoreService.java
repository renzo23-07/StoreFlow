package com.storeflow.api.stores.service;

import com.storeflow.api.identity.entity.User;
import com.storeflow.api.identity.repository.UserRepository;
import com.storeflow.api.stores.entity.Store;
import com.storeflow.api.stores.entity.StoreMember;
import com.storeflow.api.stores.entity.StoreRole;
import com.storeflow.api.stores.repository.StoreMemberRepository;
import com.storeflow.api.stores.repository.StoreRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class StoreService {

    private final UserRepository userRepository;
    private final StoreRepository storeRepository;
    private final StoreMemberRepository memberRepository;

    public StoreService(
            UserRepository userRepository,
            StoreRepository storeRepository,
            StoreMemberRepository storeMemberRepository
    ){
        this.userRepository = userRepository;
        this.storeRepository = storeRepository;
        this.memberRepository = storeMemberRepository;
    }

    @Transactional
    public Store createStore(Long creatorId, String name)
    {
        // validar el nombre de la tienda
        if(name == null || name.isBlank())
        {
            throw new IllegalArgumentException("El nombre de la tienda es obligatorio");
        }

        String storeName = name.strip();

        if(storeName.length() > 160)
        {
            throw new IllegalArgumentException("El nombre no puede superar los 160 caracteres");
        }

        //buscar al usuario creador
        User creator = userRepository.findById(creatorId).orElseThrow(()->new IllegalArgumentException("El usuario no existe"));

        //verificamos que el usuario creador este activo
        if(!creator.isActive())
        {
            throw new IllegalStateException("El usuario se encuentra inactivo");
        }

        //pasando las validaciones se crea la tienda
        Store store = new Store(creator, storeName);
        storeRepository.save(store);

        //asociamos al usuario como propietario de la tienda
        StoreMember storeMember = new StoreMember(store, creator, StoreRole.OWNER);

        memberRepository.save(storeMember);

        return store;
    }
}
