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
import gr.aueb.cf.best.mapper.Mapper;
import gr.aueb.cf.best.model.ProfessorProfile;
import gr.aueb.cf.best.model.ThesisStatus;
import gr.aueb.cf.best.model.ThesisTopic;
import gr.aueb.cf.best.model.User;
import gr.aueb.cf.best.repository.ProfessorProfileRepository;
import gr.aueb.cf.best.repository.ThesisRepository;
import gr.aueb.cf.best.repository.ThesisTopicRepository;
import gr.aueb.cf.best.specification.TopicSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TopicService implements ITopicService {
    private final ThesisTopicRepository topicRepository;
    private final ThesisRepository thesisRepository;
    private final ProfessorProfileRepository professorProfileRepository;
    private final Mapper mapper;

    @Override
    @Transactional(readOnly = true)
    public PageDTO<TopicReadOnlyDTO> getTopics(TopicFilters filters, Pageable pageable, User viewer) {
        return PageDTO.of(topicRepository
                .findAll(TopicSpecification.build(filters, viewer), pageable)
                .map(mapper::mapToTopicReadOnlyDTO));
    }

    @Override
    @Transactional(readOnly = true)
    public TopicReadOnlyDTO getTopic(UUID uuid, User viewer) throws EntityNotFoundException {
        ThesisTopic topic = topicRepository.findOne(TopicSpecification.visibleTo(viewer)
                        .and((root, query, cb) -> cb.equal(root.get("uuid"), uuid)))
                .orElseThrow(() -> notFound(uuid));
        return mapper.mapToTopicReadOnlyDTO(topic);
    }

    @Override
    @Transactional(rollbackFor = { EntityNotAuthorizedException.class, EntityInvalidArgumentException.class,
            EntityInvalidStateException.class })
    public TopicReadOnlyDTO createTopic(TopicInsertDTO dto, User professor)
            throws EntityNotAuthorizedException, EntityInvalidArgumentException, EntityInvalidStateException {
        // Το τμήμα του θέματος είναι το τμήμα του καθηγητή.
        ProfessorProfile profile = professorProfileRepository.findByUser(professor)
                .orElseThrow(() -> new EntityInvalidStateException("ProfessorProfile",
                        "Your account has no professor profile; ask an administrator"));

        ThesisTopic topic = ThesisTopic.create(professor, dto.title(), dto.description(),
                profile.getDepartment(), dto.academicYear(), dto.maxStudents());
        topicRepository.save(topic);

        log.info("Topic created uuid={} by professor uuid={}", topic.getUuid(), professor.getUuid());
        return mapper.mapToTopicReadOnlyDTO(topic);
    }

    @Override
    @Transactional(rollbackFor = { EntityNotFoundException.class, EntityNotAuthorizedException.class,
            EntityInvalidStateException.class, EntityInvalidArgumentException.class })
    public TopicReadOnlyDTO updateTopic(UUID uuid, TopicUpdateDTO dto, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException,
            EntityInvalidArgumentException {
        ThesisTopic topic = findTopic(uuid);
        long approved = thesisRepository.countByTopicAndStatusIn(topic, ThesisStatus.APPROVED);
        topic.update(actor, dto.title(), dto.description(), dto.maxStudents(), approved);

        log.info("Topic updated uuid={}", uuid);
        return mapper.mapToTopicReadOnlyDTO(topic);
    }

    @Override
    @Transactional(rollbackFor = { EntityNotFoundException.class, EntityNotAuthorizedException.class,
            EntityInvalidStateException.class })
    public TopicReadOnlyDTO publishTopic(UUID uuid, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException {
        ThesisTopic topic = findTopic(uuid);
        topic.publish(actor);

        log.info("Topic published uuid={}", uuid);
        return mapper.mapToTopicReadOnlyDTO(topic);
    }

    @Override
    @Transactional(rollbackFor = { EntityNotFoundException.class, EntityNotAuthorizedException.class,
            EntityInvalidStateException.class })
    public TopicReadOnlyDTO archiveTopic(UUID uuid, User actor)
            throws EntityNotFoundException, EntityNotAuthorizedException, EntityInvalidStateException {
        ThesisTopic topic = findTopic(uuid);
        topic.archive(actor, thesisRepository.existsByTopicAndStatusIn(topic, ThesisStatus.ACTIVE));

        log.info("Topic archived uuid={}", uuid);
        return mapper.mapToTopicReadOnlyDTO(topic);
    }

    private ThesisTopic findTopic(UUID uuid) throws EntityNotFoundException {
        return topicRepository.findByUuid(uuid).orElseThrow(() -> notFound(uuid));
    }

    private static EntityNotFoundException notFound(UUID uuid) {
        return new EntityNotFoundException("ThesisTopic", "Thesis topic " + uuid + " not found");
    }
}
