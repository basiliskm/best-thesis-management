package gr.aueb.cf.best.service;

import gr.aueb.cf.best.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.best.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.best.core.exceptions.EntityNotAuthorizedException;
import gr.aueb.cf.best.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.best.core.filters.TopicFilters;
import gr.aueb.cf.best.dto.PageDTO;
import gr.aueb.cf.best.dto.TopicInsertDTO;
import gr.aueb.cf.best.dto.TopicReadOnlyDTO;
import gr.aueb.cf.best.dto.TopicUpdateDTO;
import gr.aueb.cf.best.model.User;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ITopicService {
    PageDTO<TopicReadOnlyDTO> getTopics(TopicFilters filters, Pageable pageable, User viewer);

    TopicReadOnlyDTO getTopic(UUID uuid, User viewer) throws EntityNotFoundException;

    TopicReadOnlyDTO createTopic(TopicInsertDTO dto, User professor)
            throws EntityNotAuthorizedException, EntityInvalidArgumentException, EntityInvalidStateException;

    TopicReadOnlyDTO updateTopic(UUID uuid, TopicUpdateDTO dto, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException,
            EntityInvalidArgumentException;

    TopicReadOnlyDTO publishTopic(UUID uuid, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException;

    TopicReadOnlyDTO archiveTopic(UUID uuid, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException;
}
