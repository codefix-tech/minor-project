import 'dart:convert';
import 'dart:math' as math;
import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;
import '../../../core/config/app_config.dart';

/// Place suggestion entity returned by autocomplete search.
class PlaceSuggestion {
  const PlaceSuggestion({
    required this.id,
    required this.name,
    required this.area,
    required this.fullAddress,
    this.latitude,
    this.longitude,
    this.isGooglePlace = false,
  });

  final String id;
  final String name;
  final String area;
  final String fullAddress;
  final double? latitude;
  final double? longitude;
  final bool isGooglePlace;

  PlaceSuggestion copyWith({
    double? latitude,
    double? longitude,
  }) {
    return PlaceSuggestion(
      id: id,
      name: name,
      area: area,
      fullAddress: fullAddress,
      latitude: latitude ?? this.latitude,
      longitude: longitude ?? this.longitude,
      isGooglePlace: isGooglePlace,
    );
  }
}

/// Rich search result containing suggestions and any service diagnostics.
class PlacesSearchResult {
  const PlacesSearchResult({
    required this.suggestions,
    this.apiErrorMessage,
    this.isFromGoogle = false,
  });

  final List<PlaceSuggestion> suggestions;
  final String? apiErrorMessage;
  final bool isFromGoogle;
}

/// Real-time Google Places Autocomplete, OpenStreetMap Nominatim Live Fallback,
/// and Geocoding Service with local civic database.
class PlacesService {
  PlacesService({http.Client? client}) : _client = client ?? http.Client();

  final http.Client _client;

  String? _lastErrorMessage;
  String? get lastErrorMessage => _lastErrorMessage;

  /// Curated regional civic database for Dehradun, Uttarakhand.
  static const List<PlaceSuggestion> civicLandmarks = [
    PlaceSuggestion(
      id: 'civic-1',
      name: 'Clock Tower (Ghanta Ghar)',
      area: 'City Center, Rajpur Road',
      fullAddress: 'Clock Tower, Rajpur Road, Dehradun, Uttarakhand 248001',
      latitude: 30.3256,
      longitude: 78.0437,
    ),
    PlaceSuggestion(
      id: 'civic-2',
      name: 'Rajpur Road (Jakhan)',
      area: 'Jakhan Commercial Zone',
      fullAddress: 'Rajpur Road, Jakhan, Dehradun, Uttarakhand 248001',
      latitude: 30.3650,
      longitude: 78.0700,
    ),
    PlaceSuggestion(
      id: 'civic-3',
      name: 'ISBT Crossing (Clement Town)',
      area: 'Transport & Highway Hub',
      fullAddress: 'ISBT Crossing, Clement Town, Dehradun, Uttarakhand 248002',
      latitude: 30.2689,
      longitude: 78.0074,
    ),
    PlaceSuggestion(
      id: 'civic-4',
      name: 'Ballupur Chowk (GMS Road)',
      area: 'Ballupur Junction',
      fullAddress: 'Ballupur Chowk, GMS Road, Dehradun, Uttarakhand 248001',
      latitude: 30.3340,
      longitude: 78.0120,
    ),
    PlaceSuggestion(
      id: 'civic-5',
      name: 'Paltan Bazar',
      area: 'Main Market Area',
      fullAddress: 'Paltan Bazar, Near Clock Tower, Dehradun, Uttarakhand 248001',
      latitude: 30.3212,
      longitude: 78.0410,
    ),
    PlaceSuggestion(
      id: 'civic-6',
      name: 'Sahastradhara Road (IT Park)',
      area: 'IT Park & Residential Zone',
      fullAddress: 'Sahastradhara Road, IT Park, Dehradun, Uttarakhand 248001',
      latitude: 30.3614,
      longitude: 78.0816,
    ),
    PlaceSuggestion(
      id: 'civic-7',
      name: 'Forest Research Institute (FRI)',
      area: 'Chakrata Road, Kaulagarh',
      fullAddress: 'Forest Research Institute, Chakrata Road, Dehradun, Uttarakhand 248006',
      latitude: 30.3438,
      longitude: 77.9996,
    ),
    PlaceSuggestion(
      id: 'civic-8',
      name: 'Dehradun Railway Station',
      area: 'Prince Chowk, Station Road',
      fullAddress: 'Dehradun Railway Station, Prince Chowk, Dehradun, Uttarakhand 248001',
      latitude: 30.3143,
      longitude: 78.0332,
    ),
    PlaceSuggestion(
      id: 'civic-9',
      name: 'Parade Ground',
      area: 'Lansdowne Chowk',
      fullAddress: 'Parade Ground, Dehradun, Uttarakhand 248001',
      latitude: 30.3237,
      longitude: 78.0487,
    ),
    PlaceSuggestion(
      id: 'civic-10',
      name: 'Prem Nagar Market',
      area: 'Chakrata Road West',
      fullAddress: 'Prem Nagar, Chakrata Road, Dehradun, Uttarakhand 248007',
      latitude: 30.3333,
      longitude: 77.9602,
    ),
    PlaceSuggestion(
      id: 'civic-11',
      name: 'Mussoorie Diversion',
      area: 'Malsi / Rajpur',
      fullAddress: 'Mussoorie Diversion, Rajpur Road, Dehradun, Uttarakhand 248009',
      latitude: 30.3821,
      longitude: 78.0801,
    ),
    PlaceSuggestion(
      id: 'civic-12',
      name: 'Doon Hospital (Gandhi Road)',
      area: 'Medical Zone',
      fullAddress: 'Government Doon Medical College Hospital, Dehradun, Uttarakhand 248001',
      latitude: 30.3198,
      longitude: 78.0376,
    ),
  ];

  /// Queries Google Places Autocomplete API, falling back cleanly to live online geocoding
  /// and local civic landmarks if Google API billing is pending or unauthorized.
  Future<PlacesSearchResult> searchPlacesDetailed(String query) async {
    final cleanQuery = query.trim();
    if (cleanQuery.isEmpty) {
      _lastErrorMessage = null;
      return const PlacesSearchResult(suggestions: civicLandmarks);
    }

    // 1. Try Google Places Autocomplete (New or Legacy)
    if (AppConfig.hasGooglePlacesKey) {
      try {
        final legacyUri = Uri.parse(
          'https://maps.googleapis.com/maps/api/place/autocomplete/json?'
          'input=${Uri.encodeComponent(cleanQuery)}&'
          'components=country:in&'
          'location=30.3165,78.0322&radius=50000&'
          'key=${AppConfig.googlePlacesApiKey}',
        );

        final response = await _client.get(legacyUri).timeout(const Duration(seconds: 4));
        if (response.statusCode == 200) {
          final data = jsonDecode(response.body) as Map<String, dynamic>;
          final status = data['status'] as String?;

          if (status == 'OK') {
            final predictions = data['predictions'] as List<dynamic>?;
            if (predictions != null && predictions.isNotEmpty) {
              _lastErrorMessage = null;
              final list = predictions.map((p) {
                final placeId = p['place_id'] as String? ?? 'p-${DateTime.now().millisecondsSinceEpoch}';
                final desc = p['description'] as String? ?? cleanQuery;
                final structured = p['structured_formatting'] as Map<String, dynamic>?;
                final mainText = structured?['main_text'] as String? ?? desc.split(',').first;
                final secondaryText = structured?['secondary_text'] as String? ?? 'Arunachal Pradesh, India';

                return PlaceSuggestion(
                  id: placeId,
                  name: mainText,
                  area: secondaryText,
                  fullAddress: desc,
                  isGooglePlace: true,
                );
              }).toList();

              return PlacesSearchResult(suggestions: list, isFromGoogle: true);
            }
          } else if (status == 'REQUEST_DENIED' || status == 'OVER_QUERY_LIMIT') {
            final err = data['error_message'] as String? ?? status;
            _lastErrorMessage = 'Google Places API: $err';
            if (kDebugMode) {
              debugPrint('[PlacesService] Google Places denied: $err');
            }
          }
        }
      } catch (e) {
        _lastErrorMessage = 'Google Places connection error: $e';
        if (kDebugMode) {
          debugPrint('[PlacesService] Google Places Autocomplete query error: $e');
        }
      }
    }

    // 2. Query Live OpenStreetMap Nominatim Geocoder
    List<PlaceSuggestion> liveResults = [];
    try {
      final nominatimUri = Uri.parse(
        'https://nominatim.openstreetmap.org/search?'
        'q=${Uri.encodeComponent(cleanQuery)}&'
        'format=json&'
        'countrycodes=in&'
        'limit=6',
      );

      final nomResponse = await _client.get(
        nominatimUri,
        headers: {'User-Agent': 'SmartGrievanceApp/1.0'},
      ).timeout(const Duration(seconds: 4));

      if (nomResponse.statusCode == 200) {
        final items = jsonDecode(nomResponse.body) as List<dynamic>;
        for (final item in items) {
          final displayName = item['display_name'] as String? ?? '';
          final parts = displayName.split(',');
          final name = parts.isNotEmpty ? parts.first.trim() : cleanQuery;
          final area = parts.length > 1 ? parts.sublist(1, math.min(3, parts.length)).join(',').trim() : 'India';
          final lat = double.tryParse(item['lat']?.toString() ?? '');
          final lon = double.tryParse(item['lon']?.toString() ?? '');

          liveResults.add(
            PlaceSuggestion(
              id: 'osm-${item['place_id']}',
              name: name,
              area: area,
              fullAddress: displayName,
              latitude: lat,
              longitude: lon,
              isGooglePlace: false,
            ),
          );
        }
      }
    } catch (e) {
      if (kDebugMode) {
        debugPrint('[PlacesService] Nominatim fallback failed: $e');
      }
    }

    // 3. Local curated landmarks match
    final q = cleanQuery.toLowerCase();
    final localMatches = civicLandmarks.where((place) {
      return place.name.toLowerCase().contains(q) ||
          place.area.toLowerCase().contains(q) ||
          place.fullAddress.toLowerCase().contains(q);
    }).toList();

    // Merge live results with local matches (avoid duplicates)
    final combined = <PlaceSuggestion>[...liveResults];
    for (final loc in localMatches) {
      if (!combined.any((p) => p.name.toLowerCase() == loc.name.toLowerCase())) {
        combined.add(loc);
      }
    }

    return PlacesSearchResult(
      suggestions: combined,
      apiErrorMessage: _lastErrorMessage,
      isFromGoogle: false,
    );
  }

  /// Convenience wrapper returning just suggestions list.
  Future<List<PlaceSuggestion>> searchPlaces(String query) async {
    final result = await searchPlacesDetailed(query);
    return result.suggestions;
  }

  /// Resolves exact lat/lng coordinates for a Place suggestion.
  Future<PlaceSuggestion> resolveCoordinates(PlaceSuggestion suggestion) async {
    if (suggestion.latitude != null && suggestion.longitude != null) {
      return suggestion;
    }

    if (suggestion.isGooglePlace && AppConfig.hasGooglePlacesKey) {
      try {
        final uri = Uri.parse(
          'https://maps.googleapis.com/maps/api/place/details/json?'
          'place_id=${suggestion.id}&'
          'fields=geometry,formatted_address,name&'
          'key=${AppConfig.googlePlacesApiKey}',
        );

        final response = await _client.get(uri).timeout(const Duration(seconds: 4));
        if (response.statusCode == 200) {
          final data = jsonDecode(response.body) as Map<String, dynamic>;
          final result = data['result'] as Map<String, dynamic>?;
          final location = result?['geometry']?['location'] as Map<String, dynamic>?;
          if (location != null) {
            final double lat = (location['lat'] as num).toDouble();
            final double lng = (location['lng'] as num).toDouble();
            final formatted = result?['formatted_address'] as String? ?? suggestion.fullAddress;

            return PlaceSuggestion(
              id: suggestion.id,
              name: suggestion.name,
              area: suggestion.area,
              fullAddress: formatted,
              latitude: lat,
              longitude: lng,
              isGooglePlace: true,
            );
          }
        }
      } catch (e) {
        if (kDebugMode) {
          debugPrint('[PlacesService] Google Place Details failed: $e');
        }
      }
    }

    return suggestion.copyWith(
      latitude: AppConfig.defaultLatitude,
      longitude: AppConfig.defaultLongitude,
    );
  }

  /// Reverse geocodes coordinates to a human-readable street address.
  Future<String> reverseGeocode(double latitude, double longitude) async {
    // 1. Try Google Geocoding
    if (AppConfig.hasGooglePlacesKey) {
      try {
        final uri = Uri.parse(
          'https://maps.googleapis.com/maps/api/geocode/json?'
          'latlng=$latitude,$longitude&'
          'key=${AppConfig.googlePlacesApiKey}',
        );

        final response = await _client.get(uri).timeout(const Duration(seconds: 4));
        if (response.statusCode == 200) {
          final data = jsonDecode(response.body) as Map<String, dynamic>;
          if (data['status'] == 'OK') {
            final results = data['results'] as List<dynamic>?;
            if (results != null && results.isNotEmpty) {
              final formatted = results.first['formatted_address'] as String?;
              if (formatted != null && formatted.isNotEmpty) {
                return formatted;
              }
            }
          }
        }
      } catch (e) {
        if (kDebugMode) {
          debugPrint('[PlacesService] Google Reverse Geocoding failed: $e');
        }
      }
    }

    // 2. Try Nominatim Reverse Geocoding
    try {
      final nomUri = Uri.parse(
        'https://nominatim.openstreetmap.org/reverse?'
        'lat=$latitude&lon=$longitude&format=json',
      );

      final nomResponse = await _client.get(
        nomUri,
        headers: {'User-Agent': 'SmartGrievanceApp/1.0'},
      ).timeout(const Duration(seconds: 4));

      if (nomResponse.statusCode == 200) {
        final data = jsonDecode(nomResponse.body) as Map<String, dynamic>;
        final displayName = data['display_name'] as String?;
        if (displayName != null && displayName.isNotEmpty) {
          return displayName;
        }
      }
    } catch (e) {
      if (kDebugMode) {
        debugPrint('[PlacesService] Nominatim Reverse Geocoding failed: $e');
      }
    }

    // 3. Fallback: Find closest local landmark
    PlaceSuggestion? closest;
    double minDistance = double.infinity;
    for (final landmark in civicLandmarks) {
      if (landmark.latitude != null && landmark.longitude != null) {
        final dLat = landmark.latitude! - latitude;
        final dLng = landmark.longitude! - longitude;
        final dist = math.sqrt(dLat * dLat + dLng * dLng);
        if (dist < minDistance) {
          minDistance = dist;
          closest = landmark;
        }
      }
    }

    if (closest != null && minDistance < 0.015) {
      return 'Near ${closest.name}, ${closest.area}, Dehradun, Uttarakhand';
    }

    return 'Dehradun, Uttarakhand (${latitude.toStringAsFixed(4)}° N, ${longitude.toStringAsFixed(4)}° E)';
  }
}
