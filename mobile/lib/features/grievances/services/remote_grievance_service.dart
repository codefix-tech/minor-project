import 'package:flutter/foundation.dart';
import '../../../core/network/api_client.dart';
import '../models/grievance_model.dart';
import 'grievance_service.dart';

/// Production GrievanceService backed by `/api/v1/grievances/*` REST API.
/// Falls back to [StubGrievanceService] only in debug/test when offline (503/401).
class RemoteGrievanceService implements GrievanceService {
  RemoteGrievanceService({StubGrievanceService? fallback})
      : _fallback = fallback ?? StubGrievanceService();

  final StubGrievanceService _fallback;

  Future<bool> _hasToken() async {
    try {
      final token = await ApiClient.getToken();
      return token != null && token.isNotEmpty;
    } catch (_) {
      return false;
    }
  }

  @override
  Future<List<Grievance>> getMyGrievances() async {
    if (!await _hasToken() && kDebugMode) {
      return _fallback.getMyGrievances();
    }
    final res = await ApiClient.get('/grievances');
    if (res.success && res.data is List) {
      return (res.data as List)
          .whereType<Map<String, dynamic>>()
          .map(_fromJson)
          .toList();
    }
    if (_shouldFallback(res)) {
      return _fallback.getMyGrievances();
    }
    throw Exception(res.message);
  }

  @override
  Future<Grievance?> getGrievanceById(String id) async {
    if (!await _hasToken() && kDebugMode) {
      return _fallback.getGrievanceById(id);
    }
    final res = await ApiClient.get('/grievances/$id');
    if (res.success && res.data is Map<String, dynamic>) {
      return _fromJson(res.data as Map<String, dynamic>);
    }
    if (_shouldFallback(res)) {
      return _fallback.getGrievanceById(id);
    }
    return null;
  }

  @override
  Future<Grievance> submitGrievance({
    required GrievanceCategory category,
    required String title,
    required String description,
    required String locationAddress,
    double? latitude,
    double? longitude,
    List<String> attachments = const [],
    List<dynamic> attachmentBytes = const [],
  }) async {
    if (!await _hasToken() && kDebugMode) {
      return _fallback.submitGrievance(
        category: category,
        title: title,
        description: description,
        locationAddress: locationAddress,
        latitude: latitude,
        longitude: longitude,
        attachments: attachments,
        attachmentBytes: attachmentBytes,
      );
    }
    final res = await ApiClient.post('/grievances', {
      'categoryId': _categoryKey(category),
      'category': category.displayName,
      'title': title,
      'description': description,
      'locationAddress': locationAddress,
      'latitude': latitude ?? 27.1025,
      'longitude': longitude ?? 93.6160,
      'attachments': attachments,
    });

    if (res.success && res.data is Map<String, dynamic>) {
      return _fromJson(res.data as Map<String, dynamic>);
    }
    if (_shouldFallback(res)) {
      return _fallback.submitGrievance(
        category: category,
        title: title,
        description: description,
        locationAddress: locationAddress,
        latitude: latitude,
        longitude: longitude,
        attachments: attachments,
        attachmentBytes: attachmentBytes,
      );
    }
    throw Exception(res.message);
  }

  @override
  Future<List<Grievance>> getNearbyGrievances({
    double? latitude,
    double? longitude,
    GrievanceCategory? filterCategory,
  }) async {
    if (!await _hasToken() && kDebugMode) {
      return _fallback.getNearbyGrievances(
        latitude: latitude,
        longitude: longitude,
        filterCategory: filterCategory,
      );
    }
    final query = filterCategory != null
        ? '?category=${Uri.encodeQueryComponent(filterCategory.displayName)}'
        : '';
    final res = await ApiClient.get('/grievances$query');
    if (res.success && res.data is List) {
      final list = (res.data as List)
          .whereType<Map<String, dynamic>>()
          .map(_fromJson)
          .toList();
      if (filterCategory != null) {
        return list.where((g) => g.category == filterCategory).toList();
      }
      return list;
    }
    if (_shouldFallback(res)) {
      return _fallback.getNearbyGrievances(
        latitude: latitude,
        longitude: longitude,
        filterCategory: filterCategory,
      );
    }
    return const [];
  }

  @override
  Future<Grievance?> reopenGrievance({
    required String id,
    required String reason,
    required String details,
    List<String> attachments = const [],
  }) async {
    if (!await _hasToken() && kDebugMode) {
      return _fallback.reopenGrievance(
        id: id,
        reason: reason,
        details: details,
        attachments: attachments,
      );
    }
    final res = await ApiClient.post('/grievances/$id/reopen', {
      'reason': details.trim().isNotEmpty ? '$reason: $details' : reason,
      'attachments': attachments,
    });
    if (res.success && res.data is Map<String, dynamic>) {
      return _fromJson(res.data as Map<String, dynamic>);
    }
    if (_shouldFallback(res)) {
      return _fallback.reopenGrievance(
        id: id,
        reason: reason,
        details: details,
        attachments: attachments,
      );
    }
    throw Exception(res.message);
  }

  @override
  Future<Grievance?> submitFeedback({
    required String id,
    required bool isResolved,
    required int rating,
    String? comments,
  }) async {
    if (!await _hasToken() && kDebugMode) {
      return _fallback.submitFeedback(
        id: id,
        isResolved: isResolved,
        rating: rating,
        comments: comments,
      );
    }
    final res = await ApiClient.post('/grievances/$id/feedback', {
      'rating': rating,
      'comments': comments ?? '',
    });
    if (res.success) {
      return getGrievanceById(id);
    }
    if (_shouldFallback(res)) {
      return _fallback.submitFeedback(
        id: id,
        isResolved: isResolved,
        rating: rating,
        comments: comments,
      );
    }
    throw Exception(res.message);
  }

  bool _shouldFallback(ApiResponse<dynamic> res) {
    return kDebugMode &&
        (res.statusCode == 503 ||
            res.statusCode == 401 ||
            (res.statusCode == 400 &&
                res.message.startsWith('Invalid server response')));
  }

  String _categoryKey(GrievanceCategory cat) {
    return switch (cat) {
      GrievanceCategory.roads => 'potholes',
      GrievanceCategory.electricity => 'power_outage',
      GrievanceCategory.waterSupply => 'water_leakage',
      GrievanceCategory.sanitation => 'garbage_overflow',
      GrievanceCategory.education => 'education',
      GrievanceCategory.healthcare => 'healthcare',
      GrievanceCategory.otherServices => 'other',
    };
  }

  Grievance _fromJson(Map<String, dynamic> json) {
    final rawCategory = json['category']?.toString() ?? '';
    final category = _parseCategory(rawCategory);
    final status = _parseStatus(json['status']?.toString() ?? 'SUBMITTED');
    final rawAttachments = json['attachments'] as List<dynamic>? ?? const [];
    final attachments = rawAttachments.map((e) => e.toString()).toList();
    final rawTimeline = json['timeline'] as List<dynamic>? ?? const [];
    final timeline = rawTimeline.whereType<Map<String, dynamic>>().map((t) {
      return GrievanceTimelineEvent(
        title: t['title']?.toString() ?? '',
        timestamp: t['timestamp']?.toString() ?? '',
        description: t['description']?.toString(),
        isCompleted: t['isCompleted'] != false,
      );
    }).toList();

    final createdAt = json['created_at']?.toString() ?? '';
    final submittedDate = createdAt.length >= 10 ? createdAt.substring(0, 10) : 'Recently';

    return Grievance(
      id: json['id']?.toString() ?? '',
      referenceNumber: (json['reference_number'] ?? json['referenceNumber'] ?? '').toString(),
      title: json['title']?.toString() ?? '',
      description: json['description']?.toString() ?? '',
      category: category,
      status: status,
      locationAddress: (json['location_address'] ?? json['locationAddress'] ?? '').toString(),
      latitude: (json['latitude'] as num?)?.toDouble(),
      longitude: (json['longitude'] as num?)?.toDouble(),
      attachmentCount: attachments.length,
      attachmentPaths: attachments,
      submittedDate: submittedDate,
      lastUpdatedText: 'Synced with server',
      timeline: timeline,
    );
  }

  GrievanceCategory _parseCategory(String raw) {
    final lower = raw.toLowerCase();
    if (lower.contains('road') || lower.contains('pothole')) return GrievanceCategory.roads;
    if (lower.contains('elec') || lower.contains('power')) return GrievanceCategory.electricity;
    if (lower.contains('water')) return GrievanceCategory.waterSupply;
    if (lower.contains('sanit') || lower.contains('garbage')) return GrievanceCategory.sanitation;
    if (lower.contains('edu')) return GrievanceCategory.education;
    if (lower.contains('health')) return GrievanceCategory.healthcare;
    return GrievanceCategory.fromDisplayName(raw) ?? GrievanceCategory.otherServices;
  }

  GrievanceStatus _parseStatus(String raw) {
    return switch (raw.toUpperCase()) {
      'SUBMITTED' => GrievanceStatus.submitted,
      'ASSIGNED' => GrievanceStatus.assigned,
      'IN_PROGRESS' => GrievanceStatus.inProgress,
      'FIELD_INSPECTION' => GrievanceStatus.inProgress,
      'RESOLVED' => GrievanceStatus.resolved,
      'UNDER_REVIEW' => GrievanceStatus.underReview,
      'RESOLUTION_PROPOSED' => GrievanceStatus.resolutionProposed,
      'REOPENED' => GrievanceStatus.reopened,
      'REJECTED' => GrievanceStatus.rejected,
      'CLOSED' => GrievanceStatus.closed,
      _ => GrievanceStatus.submitted,
    };
  }
}
