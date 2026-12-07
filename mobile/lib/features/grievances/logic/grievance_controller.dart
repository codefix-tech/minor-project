import 'package:flutter/foundation.dart';
import '../../notifications/logic/notification_controller.dart';
import '../../notifications/models/notification_model.dart';
import '../models/grievance_model.dart';
import '../services/grievance_service.dart';
import '../services/remote_grievance_service.dart';

/// Form draft state accumulated during Screens 08, 09, 10, 11.
class GrievanceDraft {
  const GrievanceDraft({
    this.category,
    this.title = '',
    this.description = '',
    this.locationAddress = '',
    this.latitude = 30.3165,
    this.longitude = 78.0322,
    this.isLocationConfirmed = false,
    this.attachments = const [],
    this.attachmentBytes = const [],
  });

  final GrievanceCategory? category;
  final String title;
  final String description;
  final String locationAddress;
  final double latitude;
  final double longitude;
  final bool isLocationConfirmed;
  final List<String> attachments;
  final List<dynamic> attachmentBytes;

  bool get isCategoryValid => category != null;
  bool get isDetailsValid => title.trim().isNotEmpty && description.trim().isNotEmpty;
  bool get isLocationValid => isLocationConfirmed && locationAddress.trim().isNotEmpty;
  bool get isComplete => isCategoryValid && isDetailsValid && isLocationValid;

  GrievanceDraft copyWith({
    GrievanceCategory? category,
    String? title,
    String? description,
    String? locationAddress,
    double? latitude,
    double? longitude,
    bool? isLocationConfirmed,
    List<String>? attachments,
    List<dynamic>? attachmentBytes,
  }) {
    return GrievanceDraft(
      category: category ?? this.category,
      title: title ?? this.title,
      description: description ?? this.description,
      locationAddress: locationAddress ?? this.locationAddress,
      latitude: latitude ?? this.latitude,
      longitude: longitude ?? this.longitude,
      isLocationConfirmed: isLocationConfirmed ?? this.isLocationConfirmed,
      attachments: attachments ?? this.attachments,
      attachmentBytes: attachmentBytes ?? this.attachmentBytes,
    );
  }
}

/// Global/singleton or shared controller for grievance draft & tracking.
class GrievanceController extends ChangeNotifier {
  GrievanceController({GrievanceService? service})
      : _service = service ?? RemoteGrievanceService();

  static final GrievanceController instance = GrievanceController();

  final GrievanceService _service;

  GrievanceDraft _draft = const GrievanceDraft();
  GrievanceDraft get draft => _draft;

  bool _isSubmitting = false;
  bool get isSubmitting => _isSubmitting;

  String? _submissionError;
  String? get submissionError => _submissionError;

  Grievance? _lastSubmittedGrievance;
  Grievance? get lastSubmittedGrievance => _lastSubmittedGrievance;

  void selectCategory(GrievanceCategory cat) {
    _draft = _draft.copyWith(category: cat);
    notifyListeners();
  }

  void updateDetails({required String title, required String description}) {
    _draft = _draft.copyWith(title: title, description: description);
    notifyListeners();
  }

  void addAttachment(
    String path, {
    dynamic bytes,
    double? latitude,
    double? longitude,
    String? address,
  }) {
    final taggedName = (latitude != null && longitude != null)
        ? '$path [GPS: ${latitude.toStringAsFixed(5)}, ${longitude.toStringAsFixed(5)}]'
        : path;
    final list = List<String>.from(_draft.attachments)..add(taggedName);
    final bytesList = List<dynamic>.from(_draft.attachmentBytes)..add(bytes);
    _draft = _draft.copyWith(attachments: list, attachmentBytes: bytesList);

    if (latitude != null && longitude != null && !_draft.isLocationConfirmed) {
      _draft = _draft.copyWith(
        locationAddress: (address != null && address.isNotEmpty)
            ? address
            : 'Dehradun, Uttarakhand (${latitude.toStringAsFixed(4)}° N, ${longitude.toStringAsFixed(4)}° E)',
        latitude: latitude,
        longitude: longitude,
        isLocationConfirmed: true,
      );
    }
    notifyListeners();
  }

  void removeAttachment(int index) {
    if (index >= 0 && index < _draft.attachments.length) {
      final list = List<String>.from(_draft.attachments)..removeAt(index);
      final bytesList = List<dynamic>.from(_draft.attachmentBytes);
      if (index < bytesList.length) {
        bytesList.removeAt(index);
      }
      _draft = _draft.copyWith(attachments: list, attachmentBytes: bytesList);
      notifyListeners();
    }
  }

  void updateLocation({
    required String address,
    required double lat,
    required double lng,
    bool isConfirmed = true,
  }) {
    _draft = _draft.copyWith(
      locationAddress: address,
      latitude: lat,
      longitude: lng,
      isLocationConfirmed: isConfirmed,
    );
    notifyListeners();
  }

  Future<Grievance?> submit() async {
    if (!_draft.isComplete || _isSubmitting) return null;

    _isSubmitting = true;
    _submissionError = null;
    notifyListeners();

    try {
      final result = await _service.submitGrievance(
        category: _draft.category!,
        title: _draft.title,
        description: _draft.description,
        locationAddress: _draft.locationAddress,
        latitude: _draft.latitude,
        longitude: _draft.longitude,
        attachments: _draft.attachments,
        attachmentBytes: _draft.attachmentBytes,
      );

      _lastSubmittedGrievance = result;

      // Automatically register a notification for this citizen
      NotificationController.instance.addNotification(
        AppNotificationItem(
          id: 'n-${DateTime.now().millisecondsSinceEpoch}',
          type: NotificationType.submissionConfirmed,
          title: 'Grievance Registered: ${result.referenceNumber}',
          description: 'Your grievance "${result.title}" has been successfully submitted.',
          timeAgo: 'Just now',
          grievanceId: result.id,
          isRead: false,
          dateGroup: 'Today',
        ),
      );

      // Reset draft after successful registration
      _draft = const GrievanceDraft();
      _isSubmitting = false;
      notifyListeners();
      return result;
    } catch (e) {
      _submissionError = e.toString();
      _isSubmitting = false;
      notifyListeners();
      return null;
    }
  }

  Future<Grievance?> reopenGrievance({
    required String id,
    required String reason,
    required String details,
    List<String> attachments = const [],
  }) async {
    final updated = await _service.reopenGrievance(
      id: id,
      reason: reason,
      details: details,
      attachments: attachments,
    );
    if (updated != null) {
      NotificationController.instance.addNotification(
        AppNotificationItem(
          id: 'n-${DateTime.now().millisecondsSinceEpoch}',
          type: NotificationType.grievanceReopened,
          title: 'Grievance Reopened: ${updated.referenceNumber}',
          description: 'Reopen request submitted for review: $reason',
          timeAgo: 'Just now',
          grievanceId: updated.id,
          isRead: false,
          dateGroup: 'Today',
        ),
      );
      notifyListeners();
    }
    return updated;
  }

  Future<Grievance?> submitFeedback({
    required String id,
    required bool isResolved,
    required int rating,
    String? comments,
  }) async {
    final updated = await _service.submitFeedback(
      id: id,
      isResolved: isResolved,
      rating: rating,
      comments: comments,
    );
    if (updated != null) {
      NotificationController.instance.addNotification(
        AppNotificationItem(
          id: 'n-${DateTime.now().millisecondsSinceEpoch}',
          type: NotificationType.statusUpdated,
          title: 'Feedback Registered: ${updated.referenceNumber}',
          description: 'Citizen satisfaction feedback recorded ($rating/5 stars).',
          timeAgo: 'Just now',
          grievanceId: updated.id,
          isRead: false,
          dateGroup: 'Today',
        ),
      );
      notifyListeners();
    }
    return updated;
  }

  void resetDraft() {
    _draft = const GrievanceDraft();
    _submissionError = null;
    notifyListeners();
  }

  Future<List<Grievance>> fetchMyGrievances() => _service.getMyGrievances();
  Future<Grievance?> fetchGrievanceById(String id) => _service.getGrievanceById(id);
  Future<List<Grievance>> fetchNearbyGrievances({GrievanceCategory? filter}) =>
      _service.getNearbyGrievances(filterCategory: filter);
}
